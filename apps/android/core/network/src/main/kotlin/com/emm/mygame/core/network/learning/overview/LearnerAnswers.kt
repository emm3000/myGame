package com.emm.mygame.core.network.learning.overview

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.network.account.LanguageAnswer
import com.emm.mygame.core.network.account.LanguageRead
import com.emm.mygame.core.network.account.PlayerLanguages
import com.emm.mygame.core.network.account.ScaffoldVersion
import com.emm.mygame.core.network.account.toPlayerChromePhase
import com.emm.mygame.core.network.account.toPlayerScaffold
import com.emm.mygame.core.network.generated.models.LearnerOverview
import com.emm.mygame.core.network.platform.TokenStore
import com.emm.mygame.core.network.reminder.StudyAnswers
import com.emm.mygame.core.network.reminder.StudyRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class LearnerAnswers(
    private val tokenStore: TokenStore,
    private val languages: PlayerLanguages,
    private val studyAnswers: StudyAnswers,
) {

    private val _learner: MutableStateFlow<LearnerSnapshot?> = MutableStateFlow(null)

    val learner: StateFlow<LearnerSnapshot?> = _learner.asStateFlow()

    private val holding: Any = Any()

    private var lastHeldSend: Long = 0L

    init {
        tokenStore.onSessionChange(::forget)
    }

    fun sending(): LearnerRequest = LearnerRequest(
        session = tokenStore.currentSession(),
        language = languages.sending(),
        study = studyAnswers.sending(),
    )

    fun answered(request: LearnerRequest, overview: LearnerOverview): LearnerSnapshot {
        languages.answered(
            request.language,
            LanguageAnswer(
                scaffold = overview.scaffold.toPlayerScaffold(),
                scaffoldVersion = ScaffoldVersion(overview.scaffoldVersion),
                chromePhase = overview.chromePhase.toPlayerChromePhase(),
            ),
        )
        val learner: LearnerSnapshot = overview.toLearnerSnapshot()
        hold(request, learner)
        studyAnswers.learnerAnswered(request.study, learner)
        return learner
    }

    private fun hold(request: LearnerRequest, learner: LearnerSnapshot) {
        synchronized(holding) {
            if (request.session != tokenStore.currentSession() || request.study.wasSentBefore(lastHeldSend)) return
            lastHeldSend = request.study.order
            _learner.value = learner
        }
    }

    private fun forget() {
        synchronized(holding) {
            _learner.value = null
        }
    }
}

internal data class LearnerRequest(val session: Int, val language: LanguageRead, val study: StudyRequest)
