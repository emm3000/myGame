package com.emm.mygame.feature.account.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.talk.FinishedTalks
import com.emm.mygame.core.model.learning.talk.talkPeriodOf
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TalkCountViewModel(private val talks: FinishedTalks, private val zone: () -> ZoneId) : ViewModel() {

    private val _state: MutableStateFlow<TalkCountUiState> = MutableStateFlow(TalkCountUiState.Reading)

    val state: StateFlow<TalkCountUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { _state.value = TalkCountUiState.Read(talkPeriodOf(talks.log(), zone())) }
    }
}
