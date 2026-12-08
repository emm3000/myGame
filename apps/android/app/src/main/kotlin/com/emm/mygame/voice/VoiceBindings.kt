package com.emm.mygame.voice

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.speech.tts.TextToSpeech
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module

val voiceBindings: Module
    get() = module {
        single {
            TextToSpeechPhoneVoice(
                newEngine = { onStarted: TextToSpeech.OnInitListener -> TextToSpeech(androidContext(), onStarted) },
                handler = Handler(androidContext().mainLooper),
            )
        } bind PhoneVoice::class
        single {
            MediaPhoneRecorder(
                context = androidContext(),
                newRecorder = { mediaRecorderOf(androidContext()) },
                newPlayer = ::MediaPlayer,
                disk = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1)),
            )
        } bind PhoneRecorder::class
    }

// MediaRecorder(Context) starts at API 31, and minSdk 26 phones need the constructor it deprecates
@Suppress("DEPRECATION")
private fun mediaRecorderOf(context: Context): MediaRecorder =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
