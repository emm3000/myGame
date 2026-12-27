package com.emm.mygame.voice

import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import com.emm.mygame.core.model.voice.EarClosing
import com.emm.mygame.core.model.voice.Hearing

internal class HearingListener(private val onHearing: (Hearing) -> Unit) : RecognitionListener {

    override fun onReadyForSpeech(params: Bundle?) = Unit

    override fun onBeginningOfSpeech() = Unit

    override fun onRmsChanged(rmsdB: Float) = Unit

    override fun onBufferReceived(buffer: ByteArray?) = Unit

    override fun onEndOfSpeech() = Unit

    override fun onEvent(eventType: Int, params: Bundle?) = Unit

    override fun onPartialResults(partialResults: Bundle?) {
        tellWords(partialResults)
    }

    override fun onResults(results: Bundle?) {
        tellWords(results)
        onHearing(Hearing.Closed(EarClosing.HeardSilence))
    }

    override fun onError(error: Int) {
        onHearing(Hearing.Closed(closingOf(error)))
    }

    private fun tellWords(results: Bundle?) {
        val guesses: List<String> = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
        guesses.firstOrNull()?.takeIf(String::isNotBlank)?.let { words: String -> onHearing(Hearing.WordsSoFar(words)) }
    }
}

private fun closingOf(error: Int): EarClosing = when (error) {
    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> EarClosing.HeardSilence

    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> EarClosing.NoEnglish

    else -> EarClosing.Failed
}
