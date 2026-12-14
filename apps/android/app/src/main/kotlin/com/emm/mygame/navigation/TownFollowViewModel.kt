package com.emm.mygame.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.town.TownRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class TownFollowViewModel(
    private val towns: TownRepository,
    private val learner: LearnerRepository,
) : ViewModel() {

    private var reading: Job? = null

    private var learnerOpening: Job? = null

    fun onIntent(intent: TownFollowIntent) {
        when (intent) {
            is TownFollowIntent.ScreenShown ->
                if (intent.isLearnerReadOnOpen && learner.learner.value == null) readLearnerOnOpen()
            TownFollowIntent.TaskAnswered -> readAnew()
        }
    }

    private fun readAnew() {
        reading?.cancel()
        reading = viewModelScope.launch { towns.readSentAfterNow() }
    }

    private fun readLearnerOnOpen() {
        if (learnerOpening?.isActive == true) return
        learnerOpening = viewModelScope.launch { learner.read() }
    }
}
