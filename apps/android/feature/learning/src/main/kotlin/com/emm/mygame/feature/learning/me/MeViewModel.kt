package com.emm.mygame.feature.learning.me

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.reads.ReadAnswer
import com.emm.mygame.core.model.learning.reads.readUntilReached
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.feature.learning.words.keepWordsCurrent
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock

class MeViewModel(
    private val words: LearnerWordsRepository,
    private val learner: LearnerRepository,
    private val clock: Clock,
) : ViewModel() {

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
        _state.value = when (val shown: MeUiState = _state.value) {
            MeUiState.Loading -> return
            MeUiState.Failed -> MeUiState.Loading
            is MeUiState.Content -> {
                if (shown.lastRead != MeUiState.LastRead.Failed) return
                shown.copy(lastRead = MeUiState.LastRead.Reading)
            }
        }
        read()
    }

    private fun read() {
        reading?.cancel()
        reading = viewModelScope.launch { keepWordsCurrent(learner.learner, clock, ::readShown) }
    }

    private suspend fun readShown() {
        val read: LearnerWords = readUntilReached(::readWords, onUnreachable = ::fail) ?: return
        _state.value = read.toMe()
    }

    private fun fail() {
        _state.value = when (val shown: MeUiState = _state.value) {
            MeUiState.Loading, MeUiState.Failed -> MeUiState.Failed
            is MeUiState.Content -> shown.copy(learnedLast = emptyList(), lastRead = MeUiState.LastRead.Failed)
        }
    }

    private fun hide() {
        reading?.cancel()
        val held: MeUiState.Content = _state.value as? MeUiState.Content ?: return
        val lastRead: MeUiState.LastRead = when (held.lastRead) {
            MeUiState.LastRead.Reading -> MeUiState.LastRead.Reading
            MeUiState.LastRead.Answered, MeUiState.LastRead.Failed -> MeUiState.LastRead.Answered
        }
        _state.value = held.copy(learnedLast = emptyList(), lastRead = lastRead)
    }

    private suspend fun readWords(): ReadAnswer<LearnerWords> =
        when (val answer: LearnerWordsResult = words.readWords()) {
            is LearnerWordsResult.Read -> ReadAnswer.Read(answer.words)
            LearnerWordsResult.Unreachable -> ReadAnswer.Unreachable
        }
}
