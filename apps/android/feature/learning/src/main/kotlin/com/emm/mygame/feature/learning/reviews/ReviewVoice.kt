package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.SentenceComparison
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

    fun dealtOn(card: ReviewUiState.ReviewCard): ReviewUiState.ReviewCard {
        if (card.wordId != shownWord) shownWord = null
        return drawnOn(card)
    }

    fun drawnOn(card: ReviewUiState.ReviewCard): ReviewUiState.ReviewCard = when (card) {
        is ReviewUiState.ReviewCard.Recognition -> recognitionDrawnOn(card)
        is ReviewUiState.ReviewCard.Recall -> card.copy(listen = listen)
        is ReviewUiState.ReviewCard.Sentence -> card.copy(listen = listen)
    }

    fun tapListen(state: ReviewUiState) {
        val heard: SpokenFrame = (state as? ReviewUiState.Reviewing)?.spokenFrame() ?: return
        if (voice.isSounding.value) return voice.stop()
        said = voice.say(heard.lines)
    }

    fun stopOwn() {
        said?.stopIfLatest()
    }

    fun leaveCard() {
        stopOwn()
        shownWord = null
    }

    private fun recognitionDrawnOn(card: ReviewUiState.ReviewCard.Recognition): ReviewUiState.ReviewCard {
        if (!listen.canListen) shownWord = card.wordId
        return card.copy(isShown = card.wordId == shownWord, listen = listen)
    }
}

private fun ReviewUiState.Reviewing.spokenFrame(): SpokenFrame? {
    val wholeFrame: String = verdictFrame ?: return card.spokenFrame()
    return SpokenFrame(wordBefore = null, text = wholeFrame)
}

private fun ReviewUiState.ReviewCard.spokenFrame(): SpokenFrame? = when (this) {
    is ReviewUiState.ReviewCard.Recognition -> SpokenFrame(wordBefore = word, text = frame.frameText())
    is ReviewUiState.ReviewCard.Recall -> null
    is ReviewUiState.ReviewCard.Sentence -> stage.spokenFrame()
}

private fun ReviewUiState.SentenceStage.spokenFrame(): SpokenFrame? = when (this) {
    ReviewUiState.SentenceStage.Reading, ReviewUiState.SentenceStage.Writing -> null
    is ReviewUiState.SentenceStage.Compared -> SpokenFrame(
        wordBefore = null,
        text = comparison.frame.joinToString(separator = "", transform = SentenceComparison.FrameSpan::text),
    )
}
