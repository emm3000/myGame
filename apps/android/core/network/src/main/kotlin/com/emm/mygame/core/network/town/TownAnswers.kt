package com.emm.mygame.core.network.town

import com.emm.mygame.core.network.platform.TokenStore
import com.emm.mygame.core.network.reminder.StudyAnswers
import com.emm.mygame.core.network.reminder.StudyRequest

internal class TownAnswers(private val tokenStore: TokenStore, private val studyAnswers: StudyAnswers) {

    fun sending(): TownRequest =
        TownRequest(session = tokenStore.currentSession(), study = studyAnswers.sending())

    fun isCurrent(request: TownRequest): Boolean = request.session == tokenStore.currentSession()

    fun isNewest(request: TownRequest): Boolean = studyAnswers.isNewest(request.study)

    fun onSessionChange(listener: () -> Unit) {
        tokenStore.onSessionChange(listener)
    }
}

internal data class TownRequest(val session: Int, val study: StudyRequest)
