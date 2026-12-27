package com.emm.mygame.voice

import android.os.Looper
import android.speech.SpeechRecognizer
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowSpeechRecognizer

internal fun latestRecognizer(): ShadowSpeechRecognizer? {
    val latest: SpeechRecognizer? = ShadowSpeechRecognizer.getLatestSpeechRecognizer()
    return latest?.let { opened: SpeechRecognizer -> Shadow.extract(opened) }
}

internal fun idleMain() {
    shadowOf(Looper.getMainLooper()).idle()
}
