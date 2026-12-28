package com.emm.mygame.voice

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.speech.tts.TextToSpeech
import com.emm.mygame.core.model.voice.PhoneEar
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.model.voice.RealCall
import com.emm.mygame.core.model.voice.TalkTakes
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.binds
import org.koin.dsl.module

val voiceBindings: Module
    get() = module {
        single {
            TextToSpeechPhoneVoice(
                newEngine = { onStarted: TextToSpeech.OnInitListener -> TextToSpeech(androidContext(), onStarted) },
                handler = Handler(androidContext().mainLooper),
            ).also { voice: TextToSpeechPhoneVoice -> androidContext().onRealCall(answered = voice::stop) }
        } bind PhoneVoice::class
        single { AudioModeRealCall(context = androidContext()) } bind RealCall::class
        single { MicrophoneHold() }
        single {
            OnDevicePhoneEar(
                context = androidContext(),
                voice = get(),
                hold = get(),
                dispatcher = Dispatchers.Main.immediate,
            )
        } bind PhoneEar::class
        single {
            MediaPhoneRecorder(
                context = androidContext(),
                hold = get(),
                newRecorder = { mediaRecorderOf(androidContext()) },
                newPlayer = ::MediaPlayer,
                dispatcher = Dispatchers.IO,
                lengthOf = ::recordedLengthOf,
            )
        } binds arrayOf(PhoneRecorder::class, TalkTakes::class)
    }

// MediaRecorder(Context) starts at API 31, and minSdk 26 phones need the constructor it deprecates
@Suppress("DEPRECATION")
private fun mediaRecorderOf(context: Context): MediaRecorder =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
