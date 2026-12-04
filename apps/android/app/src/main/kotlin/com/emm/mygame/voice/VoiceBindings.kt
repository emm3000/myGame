package com.emm.mygame.voice

import com.emm.mygame.core.model.voice.PhoneVoice
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module

val voiceBindings: Module
    get() = module {
        single { TextToSpeechPhoneVoice(context = androidContext()) } bind PhoneVoice::class
    }
