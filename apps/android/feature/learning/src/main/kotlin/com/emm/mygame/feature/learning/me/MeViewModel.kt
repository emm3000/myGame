package com.emm.mygame.feature.learning.me

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.reads.ReadAnswer
import com.emm.mygame.core.model.learning.reads.readUntilReached
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MeViewModel(private val words: LearnerWordsRepository) : ViewModel() {

    private val _state: MutableStateFlow<MeUiState> = MutableStateFlow(MeUiState.Loading)
    val state: StateFlow<MeUiState> = _state.asStateFlow()

    private var reading: Job? = null

    fun onIntent(intent: MeIntent) {
        when (intent) {
            MeIntent.ScreenShown -> read()
            MeIntent.ScreenHidden -> hide()
            MeIntent.RetryTapped -> retry()
        }
    }

    private fun retry() {
        if (_state.value != MeUiState.Failed) return
        _state.value = MeUiState.Loading
        read()
    }

    private fun read() {
        reading?.cancel()
        reading = viewModelScope.launch {
            val read: LearnerWords = readUntilReached(::readWords, onUnreachable = ::fail) ?: return@launch
            _state.value = read.toMe()
        }
    }

    private fun fail() {
        if (_state.value == MeUiState.Loading) _state.value = MeUiState.Failed
    }

    private fun hide() {
        reading?.cancel()
        val held: MeUiState.Content = _state.value as? MeUiState.Content ?: return
        _state.value = held.copy(learnedLast = emptyList())
    }

    private suspend fun readWords(): ReadAnswer<LearnerWords> =
        when (val answer: LearnerWordsResult = words.readWords()) {
            is LearnerWordsResult.Read -> ReadAnswer.Read(answer.words)
            LearnerWordsResult.Unreachable -> ReadAnswer.Unreachable
        }
}
