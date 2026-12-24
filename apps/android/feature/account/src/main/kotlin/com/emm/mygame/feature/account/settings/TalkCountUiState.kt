package com.emm.mygame.feature.account.settings

import com.emm.mygame.core.model.learning.talk.TalkPeriod

sealed interface TalkCountUiState {

    data object Reading : TalkCountUiState

    data class Read(val period: TalkPeriod?) : TalkCountUiState
}
