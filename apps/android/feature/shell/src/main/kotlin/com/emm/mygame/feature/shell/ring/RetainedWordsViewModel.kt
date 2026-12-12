package com.emm.mygame.feature.shell.ring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RetainedWordsViewModel(
    private val learner: LearnerRepository,
    private val doesScreenReadLearner: Boolean,
) : ViewModel() {

    private var held: LearnerSnapshot.RetainedWords? = learner.learner.value?.retainedWords

    private val _state: MutableStateFlow<RetainedWordsUiState> =
        MutableStateFlow(uiStateOf(previous = null, next = held))

    val state: StateFlow<RetainedWordsUiState> = _state.asStateFlow()

    private var reading: Job? = null

    init {
        viewModelScope.launch { learner.learner.collect { next: LearnerSnapshot? -> hold(next?.retainedWords) } }
    }

    fun onIntent(intent: RetainedWordsIntent) {
        when (intent) {
            RetainedWordsIntent.ScreenShown -> read()
            RetainedWordsIntent.ScreenHidden -> reading?.cancel()
        }
    }

    private fun hold(next: LearnerSnapshot.RetainedWords?) {
        _state.value = uiStateOf(previous = held, next = next)
        held = next
    }

    private fun read() {
        if (doesScreenReadLearner) return
        reading?.cancel()
        reading = viewModelScope.launch { learner.read() }
    }
}

private fun uiStateOf(
    previous: LearnerSnapshot.RetainedWords?,
    next: LearnerSnapshot.RetainedWords?,
): RetainedWordsUiState {
    if (next == null) return RetainedWordsUiState.Hidden
    return RetainedWordsUiState.Shown(
        count = next.count,
        total = next.total,
        countBefore = countBefore(previous, next),
    )
}

private fun countBefore(previous: LearnerSnapshot.RetainedWords?, next: LearnerSnapshot.RetainedWords): Int {
    if (previous == null || previous.total != next.total) return next.count
    return minOf(previous.count, next.count)
}
