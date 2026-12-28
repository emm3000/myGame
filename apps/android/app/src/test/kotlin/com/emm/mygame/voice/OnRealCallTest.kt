package com.emm.mygame.voice

import android.app.Application
import android.media.AudioManager
import android.os.Looper
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class OnRealCallTest {

    private val application: Application = RuntimeEnvironment.getApplication()

    private val audio: AudioManager = application.getSystemService(AudioManager::class.java)

    private fun answersAfter(vararg modes: Int): Int {
        var answered = 0
        application.onRealCall { answered += 1 }
        modes.forEach { mode: Int ->
            audio.mode = mode
            shadowOf(Looper.getMainLooper()).idle()
        }
        return answered
    }

    @Test
    fun `a call answered with the app in sight is told, on the phone's line or on another app's`() {
        assertEquals(
            listOf(1, 1),
            listOf(AudioManager.MODE_IN_CALL, AudioManager.MODE_IN_COMMUNICATION).map { mode -> answersAfter(mode) },
        )
    }

    @Test
    fun `a call that only rings is not told`() {
        assertEquals(0, answersAfter(AudioManager.MODE_RINGTONE, AudioManager.MODE_NORMAL))
    }
}
