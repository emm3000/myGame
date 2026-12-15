package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.ui.frameText
import com.emm.mygame.core.ui.voice.SpokenFrame
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class ReviewVoice(private val voice: PhoneVoice) {

    private var said: PhoneSound? = null

    val listen: ReviewUiState.ListenState
        get() = ReviewUiState.ListenState(canListen = voice.canSpeak.value, isSounding = voice.isSounding.value)

    fun follow(scope: CoroutineScope, redraw: () -> Unit) {
        listOf(voice.canSpeak, voice.isSounding).forEach { heard: StateFlow<Boolean> ->
            scope.launch { heard.collect { redraw() } }
        }
    }

    fun drawnOn(card: ReviewUiState.ReviewCard): ReviewUiState.ReviewCard = when (card) {
        is ReviewUiState.ReviewCard.Recognition -> card.copy(
            isShown = card.isShown || !listen.canListen,
            listen = listen,
        )
        is ReviewUiState.ReviewCard.Recall -> card
    }

    fun tapListen(state: ReviewUiState) {
        val card: ReviewUiState.ReviewCard? = (state as? ReviewUiState.Reviewing)?.card
        val heard: ReviewUiState.ReviewCard.Recognition = card as? ReviewUiState.ReviewCard.Recognition ?: return
        if (voice.isSounding.value) return voice.stop()
        said = voice.say(SpokenFrame(wordBefore = heard.word, text = heard.frame.frameText()).lines)
    }

    fun stopOwn() {
        said?.stopIfLatest()
    }
}
