package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.ui.frameText
import com.emm.mygame.core.ui.voice.SpokenFrame
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class ReviewVoice(private val voice: PhoneVoice) {

    private var said: PhoneSound? = null

    private var shownWord: WordId? = null

    val listen: ReviewUiState.ListenState
        get() = ReviewUiState.ListenState(canListen = voice.canSpeak.value, isSounding = voice.isSounding.value)

    fun follow(scope: CoroutineScope, redraw: () -> Unit) {
        listOf(voice.canSpeak, voice.isSounding).forEach { heard: StateFlow<Boolean> ->
            scope.launch { heard.collect { redraw() } }
        }
    }

    fun shownOn(card: ReviewUiState.ReviewCard): ReviewUiState.ReviewCard {
        shownWord = card.wordId
        return drawnOn(card)
    }

    fun drawnOn(card: ReviewUiState.ReviewCard): ReviewUiState.ReviewCard {
        if (card !is ReviewUiState.ReviewCard.Recognition) return card
        if (!listen.canListen) shownWord = card.wordId
        return card.copy(isShown = card.wordId == shownWord, listen = listen)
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

    fun leaveCard() {
        stopOwn()
        shownWord = null
    }
}
