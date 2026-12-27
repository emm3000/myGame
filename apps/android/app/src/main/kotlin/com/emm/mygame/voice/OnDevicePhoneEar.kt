package com.emm.mygame.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import com.emm.mygame.core.model.voice.EarClosing
import com.emm.mygame.core.model.voice.EarSupport
import com.emm.mygame.core.model.voice.Hearing
import com.emm.mygame.core.model.voice.PhoneEar
import com.emm.mygame.core.model.voice.PhoneVoice
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

internal class OnDevicePhoneEar(
    private val context: Context,
    private val voice: PhoneVoice,
    private val hold: MicrophoneHold,
    private val dispatcher: CoroutineDispatcher,
) : PhoneEar {

    override suspend fun support(): EarSupport = withContext(dispatcher) {
        when {
            !hasRecognizer(context) -> EarSupport.NoRecognizer
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> EarSupport.OnlyAttemptTells
            else -> toldSupport()
        }
    }

    override suspend fun askForEnglish() {
        withContext(dispatcher) {
            if (!hasRecognizer(context) || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@withContext
            withRecognizer { recognizer: SpeechRecognizer ->
                recognizer.triggerModelDownload(englishIntent())
                delay(longestDownloadAsk)
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun listen(longest: Duration): Flow<Hearing> = voice.isSounding
        .transformLatest { isVoiceSounding: Boolean -> if (!isVoiceSounding) emitAll(session(longest)) }
        .transformWhile { heard: Hearing ->
            emit(heard)
            heard !is Hearing.Closed
        }
        .flowOn(dispatcher)

    private fun session(longest: Duration): Flow<Hearing> =
        if (hasRecognizer(context)) opened(longest) else flowOf(Hearing.Closed(EarClosing.Failed))

    @RequiresApi(Build.VERSION_CODES.S)
    private fun opened(longest: Duration): Flow<Hearing> = callbackFlow {
        val holder: ProducerScope<Hearing> = this
        if (!hold.claim(holder)) {
            trySend(Hearing.Closed(EarClosing.Failed))
            close()
            return@callbackFlow
        }
        val recognizer: SpeechRecognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        var isTimeOver = false
        val tell: (Hearing) -> Unit = { heard: Hearing ->
            trySend(if (isTimeOver && heard is Hearing.Closed) Hearing.Closed(EarClosing.TimeEnded) else heard)
            if (heard is Hearing.Closed) close()
        }
        recognizer.setRecognitionListener(HearingListener(tell))
        recognizer.startListening(englishIntent())
        launch {
            delay(longest)
            isTimeOver = true
            recognizer.stopListening()
            delay(longestLastWords)
            tell(Hearing.Closed(EarClosing.TimeEnded))
        }
        awaitClose {
            recognizer.destroy()
            hold.release(holder)
        }
    }.buffer(Channel.UNLIMITED)

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private suspend fun toldSupport(): EarSupport = withRecognizer { recognizer: SpeechRecognizer ->
        val told: CompletableDeferred<EarSupport> = CompletableDeferred()
        recognizer.checkRecognitionSupport(englishIntent(), Runnable::run, SupportAnswer(told))
        withTimeoutOrNull(longestSupportAnswer) { told.await() } ?: EarSupport.OnlyAttemptTells
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private suspend fun <T> withRecognizer(use: suspend (SpeechRecognizer) -> T): T {
        val recognizer: SpeechRecognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        return try {
            use(recognizer)
        } finally {
            recognizer.destroy()
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class SupportAnswer(private val told: CompletableDeferred<EarSupport>) : RecognitionSupportCallback {

    override fun onSupportResult(recognitionSupport: RecognitionSupport) {
        told.complete(earSupportOf(recognitionSupport))
    }

    override fun onError(error: Int) {
        told.complete(EarSupport.OnlyAttemptTells)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun earSupportOf(told: RecognitionSupport): EarSupport = when {
    told.installedOnDeviceLanguages.any(::isUsEnglish) -> EarSupport.HearsEnglish
    told.supportedOnDeviceLanguages.any(::isUsEnglish) -> EarSupport.EnglishCanBeDownloaded
    told.pendingOnDeviceLanguages.any(::isUsEnglish) -> EarSupport.EnglishCanBeDownloaded
    else -> EarSupport.NoRecognizer
}

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
private fun hasRecognizer(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

private fun isUsEnglish(tag: String): Boolean = Locale.forLanguageTag(tag) == Locale.US

private fun englishIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
    .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)

private val longestSupportAnswer: Duration = 5.seconds

private val longestDownloadAsk: Duration = 5.seconds

private val longestLastWords: Duration = 2.seconds
