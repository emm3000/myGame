package com.emm.mygame.core.network.platform

import com.emm.mygame.core.model.account.SessionRepository
import com.emm.mygame.core.model.holdout.HoldoutCheckRepository
import com.emm.mygame.core.model.learning.KeepGoingRepository
import com.emm.mygame.core.model.learning.LearningRepository
import com.emm.mygame.core.model.learning.SentenceFeedbackRepository
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.placement.PlacementRepository
import com.emm.mygame.core.model.report.ReportRepository
import com.emm.mygame.core.model.town.TownRepository
import com.emm.mygame.core.model.town.TownTextRepository
import com.emm.mygame.core.network.account.ApiSessionRepository
import com.emm.mygame.core.network.account.PlayerLanguages
import com.emm.mygame.core.network.generated.apis.DefaultApi
import com.emm.mygame.core.network.generated.infrastructure.Serializer
import com.emm.mygame.core.network.holdout.ApiHoldoutCheckRepository
import com.emm.mygame.core.network.learning.ApiKeepGoingRepository
import com.emm.mygame.core.network.learning.ApiLearningRepository
import com.emm.mygame.core.network.learning.ApiSentenceFeedbackRepository
import com.emm.mygame.core.network.learning.overview.ApiLearnerRepository
import com.emm.mygame.core.network.learning.overview.LearnerAnswers
import com.emm.mygame.core.network.placement.ApiPlacementRepository
import com.emm.mygame.core.network.reminder.StudyAnswers
import com.emm.mygame.core.network.report.ApiReportRepository
import com.emm.mygame.core.network.town.ApiTownRepository
import com.emm.mygame.core.network.town.ApiTownTextRepository
import com.emm.mygame.core.network.town.TownApis
import com.emm.mygame.core.network.town.TownAnswers
import com.emm.mygame.core.network.town.TownReadFlight
import com.emm.mygame.core.network.town.guidance.ApiTownGuidance
import com.emm.mygame.core.network.town.jobs.ApiRegionReader
import com.emm.mygame.core.network.town.news.KnownTownNewsConverterFactory
import java.util.concurrent.TimeUnit
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class ApiRepositories internal constructor(
    private val endpoint: ApiEndpoint,
    private val tokenStore: TokenStore,
    private val languages: PlayerLanguages,
    private val sessionEnds: SessionEnds,
    studyAnswers: StudyAnswers,
    ioDispatcher: CoroutineDispatcher,
    clock: Clock,
) {

    constructor(
        baseUrl: String,
        tokenStore: TokenStore,
        languages: PlayerLanguages,
        sessionEnds: SessionEnds,
        studyAnswers: StudyAnswers,
        ioDispatcher: CoroutineDispatcher,
        clock: Clock,
    ) : this(
        endpoint = ApiEndpoint(baseUrl = baseUrl, newHttpClientBuilder = okHttpDefaults),
        tokenStore = tokenStore,
        languages = languages,
        sessionEnds = sessionEnds,
        studyAnswers = studyAnswers,
        ioDispatcher = ioDispatcher,
        clock = clock,
    )

    val sessions: SessionRepository by lazy {
        ApiSessionRepository(
            api = newSignedInApi(),
            openingApi = endpoint.sentOnceAccountApi(),
            mailingApi = newSentOnceSignedInApi(),
            signOutApi = endpoint.signOutApi(tokenStore = tokenStore, callTimeout = signOutTimeout),
            tokenStore = tokenStore,
            languages = languages,
            ioDispatcher = ioDispatcher,
        )
    }

    val towns: TownRepository by lazy {
        val api: DefaultApi = newSignedInApi()
        val answers = TownAnswers(tokenStore = tokenStore, languages = languages, studyAnswers = studyAnswers)
        ApiTownRepository(
            apis = TownApis(resent = api, sentOnce = newSentOnceSignedInApi()),
            ioDispatcher = ioDispatcher,
            clock = clock,
            answers = answers,
            reads = TownReadFlight(flights = CoroutineScope(SupervisorJob() + ioDispatcher), answers = answers),
            regionReader = ApiRegionReader(api = api, ioDispatcher = ioDispatcher),
            guidance = ApiTownGuidance(api = api, ioDispatcher = ioDispatcher),
        )
    }

    val texts: TownTextRepository by lazy {
        ApiTownTextRepository(
            api = newSignedInApi(),
            ioDispatcher = ioDispatcher,
        )
    }

    val keepGoing: KeepGoingRepository by lazy {
        ApiKeepGoingRepository(
            api = newSignedInApi(),
            ioDispatcher = ioDispatcher,
        )
    }

    val learner: LearnerRepository by lazy {
        ApiLearnerRepository(
            api = newSignedInApi(),
            startingApi = newSentOnceSignedInApi(),
            answers = LearnerAnswers(tokenStore = tokenStore, languages = languages, studyAnswers = studyAnswers),
            ioDispatcher = ioDispatcher,
        )
    }

    val learning: LearningRepository by lazy {
        ApiLearningRepository(
            api = newSignedInApi(),
            answeringApi = newSentOnceSignedInApi(),
            studyAnswers = studyAnswers,
            ioDispatcher = ioDispatcher,
        )
    }

    val sentenceFeedback: SentenceFeedbackRepository by lazy {
        ApiSentenceFeedbackRepository(
            api = endpoint.sentOnceSignedInApi(
                tokenStore = tokenStore,
                sessionEnds = sessionEnds,
                callTimeout = sentenceFeedbackTimeout,
            ),
            ioDispatcher = ioDispatcher,
        )
    }

    val reports: ReportRepository by lazy {
        ApiReportRepository(
            api = newSignedInApi(),
            studyAnswers = studyAnswers,
            ioDispatcher = ioDispatcher,
        )
    }

    val placements: PlacementRepository by lazy {
        ApiPlacementRepository(
            api = newSignedInApi(),
            ioDispatcher = ioDispatcher,
        )
    }

    val holdoutChecks: HoldoutCheckRepository by lazy {
        ApiHoldoutCheckRepository(
            api = newSignedInApi(),
            ioDispatcher = ioDispatcher,
        )
    }

    private fun newSignedInApi(): DefaultApi =
        endpoint.signedInApi(tokenStore = tokenStore, sessionEnds = sessionEnds)

    private fun newSentOnceSignedInApi(): DefaultApi =
        endpoint.sentOnceSignedInApi(tokenStore = tokenStore, sessionEnds = sessionEnds, callTimeout = Duration.ZERO)
}

private val signOutTimeout: Duration = 5.seconds

private val sentenceFeedbackTimeout: Duration = 30.seconds

private val okHttpDefaults: () -> OkHttpClient.Builder = OkHttpClient::Builder

private fun ApiEndpoint.signedInApi(tokenStore: TokenStore, sessionEnds: SessionEnds): DefaultApi =
    defaultApi(client = signedInClient(tokenStore = tokenStore, sessionEnds = sessionEnds, callTimeout = Duration.ZERO))

private fun ApiEndpoint.sentOnceSignedInApi(
    tokenStore: TokenStore,
    sessionEnds: SessionEnds,
    callTimeout: Duration,
): DefaultApi =
    defaultApi(
        client = signedInClient(tokenStore = tokenStore, sessionEnds = sessionEnds, callTimeout = callTimeout)
            .sendingOnce(),
    )

private fun ApiEndpoint.sentOnceAccountApi(): DefaultApi =
    defaultApi(client = newHttpClientBuilder().build().sendingOnce())

private fun OkHttpClient.sendingOnce(): OkHttpClient =
    newBuilder()
        .connectionPool(noIdleConnections())
        .retryOnConnectionFailure(false)
        .build()

private fun noIdleConnections(): ConnectionPool =
    ConnectionPool(maxIdleConnections = 0, keepAliveDuration = 1, timeUnit = TimeUnit.SECONDS)

private fun ApiEndpoint.signedInClient(
    tokenStore: TokenStore,
    sessionEnds: SessionEnds,
    callTimeout: Duration,
): OkHttpClient {
    val bearer: BearerInterceptor = BearerInterceptor(tokenStore = tokenStore) { refusedToken: String ->
        if (tokenStore.clearIfHolding(refusedToken)) sessionEnds.report()
    }
    return bearerClient(bearer = bearer, callTimeout = callTimeout)
}

private fun ApiEndpoint.signOutApi(tokenStore: TokenStore, callTimeout: Duration): DefaultApi {
    val bearer: BearerInterceptor = BearerInterceptor(tokenStore = tokenStore) {}
    return defaultApi(client = bearerClient(bearer = bearer, callTimeout = callTimeout))
}

private fun ApiEndpoint.bearerClient(bearer: BearerInterceptor, callTimeout: Duration): OkHttpClient =
    newHttpClientBuilder()
        .addInterceptor(bearer)
        .callTimeout(callTimeout.toJavaDuration())
        .boundedByCall(callTimeout)
        .build()

private fun OkHttpClient.Builder.boundedByCall(callTimeout: Duration): OkHttpClient.Builder {
    if (callTimeout == Duration.ZERO) return this
    return readTimeout(Duration.ZERO.toJavaDuration()).writeTimeout(Duration.ZERO.toJavaDuration())
}

private fun ApiEndpoint.defaultApi(client: OkHttpClient): DefaultApi {
    val json: Json = Serializer.kotlinxSerializationJson
    val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(IsoInstantConverterFactory())
        .addConverterFactory(MalformedBodyConverterFactory(KnownTownNewsConverterFactory(json)))
        .addConverterFactory(MalformedBodyConverterFactory(json.asConverterFactory("application/json".toMediaType())))
        .build()
    return retrofit.create(DefaultApi::class.java)
}
