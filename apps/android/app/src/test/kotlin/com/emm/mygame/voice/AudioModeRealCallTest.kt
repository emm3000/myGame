package com.emm.mygame.voice

import android.app.Application
import android.media.AudioManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class AudioModeRealCallTest {

    private val application: Application = RuntimeEnvironment.getApplication()

    private fun isGoingOnIn(mode: Int): Boolean {
        application.getSystemService(AudioManager::class.java).mode = mode
        return AudioModeRealCall(application).isGoingOn
    }

    @Test
    @Config(sdk = [26, 35])
    fun `a real call goes on once answered, on the phone's line or on another app's`() {
        assertEquals(
            listOf(true, true),
            listOf(AudioManager.MODE_IN_CALL, AudioManager.MODE_IN_COMMUNICATION).map(::isGoingOnIn),
        )
    }

    @Test
    fun `a call that only rings is not going on`() {
        assertEquals(
            listOf(false, false),
            listOf(AudioManager.MODE_RINGTONE, AudioManager.MODE_NORMAL).map(::isGoingOnIn),
        )
    }
}
