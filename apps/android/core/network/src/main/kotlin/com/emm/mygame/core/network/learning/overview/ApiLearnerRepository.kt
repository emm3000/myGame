package com.emm.mygame.core.network.learning.overview

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.network.account.LanguageAnswer
import com.emm.mygame.core.network.account.LanguageRead
import com.emm.mygame.core.network.account.PlayerLanguages
import com.emm.mygame.core.network.account.ScaffoldVersion
import com.emm.mygame.core.network.account.toPlayerChromePhase
import com.emm.mygame.core.network.account.toPlayerScaffold
import com.emm.mygame.core.network.generated.apis.DefaultApi
import com.emm.mygame.core.network.generated.models.BareApiError
import com.emm.mygame.core.network.generated.models.LearnerOverview
import com.emm.mygame.core.network.generated.models.StartLessonRequest
import com.emm.mygame.core.network.platform.bareKind
import com.emm.mygame.core.network.platform.wireRefusal
import java.io.IOException
import java.net.HttpURLConnection
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import retrofit2.Response

internal class ApiLearnerRepository(
    private val api: DefaultApi,
    private val startingApi: DefaultApi,
    private val languages: PlayerLanguages,
    private val ioDispatcher: CoroutineDispatcher,
) : LearnerRepository {

    override suspend fun read(): LearnerReadResult = withContext(ioDispatcher) {
        try {
            val languageRead: LanguageRead = languages.sending()
            val learner: LearnerSnapshot? = learnerOf(api.learnerGet(), languageRead)
            if (learner == null) LearnerReadResult.Unreachable else LearnerReadResult.Read(learner)
        } catch (expectedOutage: IOException) {
            LearnerReadResult.Unreachable
        } catch (expectedMalformedBody: SerializationException) {
            LearnerReadResult.Unreachable
        }
    }

    override suspend fun startLesson(lesson: LessonId): LessonStartResult = withContext(ioDispatcher) {
        try {
            val languageRead: LanguageRead = languages.sending()
            val start = StartLessonRequest(lessonId = lesson.value)
            val response: Response<LearnerOverview> = startingApi.lessonsPost(start)
            startResultOf(response, languageRead)
        } catch (expectedOutage: IOException) {
            LessonStartResult.Unreachable
        } catch (expectedMalformedBody: SerializationException) {
            LessonStartResult.Unreachable
        }
    }

    private fun startResultOf(response: Response<LearnerOverview>, languageRead: LanguageRead): LessonStartResult {
        val learner: LearnerSnapshot? = learnerOf(response, languageRead)
        if (learner != null) return LessonStartResult.Started(learner)
        if (response.code() == HttpURLConnection.HTTP_NOT_FOUND) return LessonStartResult.LessonNotFound
        val isAlreadyStudied: Boolean = response.wireRefusal()?.bareKind() == BareApiError.Kind.LessonAlreadyStudied
        return if (isAlreadyStudied) LessonStartResult.LessonAlreadyStudied else LessonStartResult.Unreachable
    }

    private fun learnerOf(response: Response<LearnerOverview>, languageRead: LanguageRead): LearnerSnapshot? {
        if (!response.isSuccessful) return null
        val learner: LearnerOverview = response.body() ?: return null
        languages.answered(
            languageRead,
            LanguageAnswer(
                scaffold = learner.scaffold.toPlayerScaffold(),
                scaffoldVersion = ScaffoldVersion(learner.scaffoldVersion),
                chromePhase = learner.chromePhase.toPlayerChromePhase(),
            ),
        )
        return learner.toLearnerSnapshot()
    }
}
