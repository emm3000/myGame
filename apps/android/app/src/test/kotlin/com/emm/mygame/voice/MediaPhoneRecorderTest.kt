package com.emm.mygame.voice

import android.Manifest
import android.app.Application
import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.ShadowMediaRecorder
import org.robolectric.shadows.util.DataSource

@RunWith(RobolectricTestRunner::class)
class MediaPhoneRecorderTest {

    private val application: Application = RuntimeEnvironment.getApplication()

    private val take: File = File(application.cacheDir, "take.m4a")

    private val recorders: MutableList<MediaRecorder> = mutableListOf()

    private val players: MutableList<MediaPlayer> = mutableListOf()

    @Before
    fun knowTheTake() {
        ShadowMediaPlayer.addMediaInfo(DataSource.toDataSource(take.path), ShadowMediaPlayer.MediaInfo(TAKE_MILLIS, 0))
    }

    private fun phoneRecorderOf(newRecorder: () -> MediaRecorder = { MediaRecorder(application) }): MediaPhoneRecorder =
        MediaPhoneRecorder(
            context = application,
            newRecorder = { newRecorder().also(recorders::add) },
            newPlayer = { MediaPlayer().also(players::add) },
        )

    private fun heldTakeOf(phone: MediaPhoneRecorder): MediaPhoneRecorder {
        phone.record()
        phone.stop()
        return phone
    }

    @Test
    fun `is not allowed to record before the player grants the microphone`() {
        assertFalse(phoneRecorderOf().isAllowed)
    }

    @Test
    fun `is allowed to record once the player grants the microphone`() {
        shadowOf(application).grantPermissions(Manifest.permission.RECORD_AUDIO)

        assertTrue(phoneRecorderOf().isAllowed)
    }

    @Test
    fun `records the microphone into the take in the app's cache`() {
        val phone: MediaPhoneRecorder = phoneRecorderOf()

        phone.record()

        val recording: ShadowMediaRecorder = shadowOf(recorders.single())
        assertEquals(
            listOf(MediaRecorder.AudioSource.MIC, take.path, ShadowMediaRecorder.STATE_RECORDING),
            listOf(recording.audioSource, recording.outputPath, recording.state),
        )
    }

    @Test
    fun `releases the recorder once the take is stopped`() {
        heldTakeOf(phoneRecorderOf())

        assertEquals(ShadowMediaRecorder.STATE_RELEASED, shadowOf(recorders.single()).state)
    }

    @Test
    fun `holds a take once it is stopped`() {
        val phone: MediaPhoneRecorder = phoneRecorderOf()
        phone.record()

        assertTrue(phone.stop())
    }

    @Test
    fun `starts no take when the recorder cannot be prepared`() {
        val phone: MediaPhoneRecorder = phoneRecorderOf(newRecorder = { UnpreparableRecorder(application) })

        assertFalse(phone.record())
    }

    @Test
    fun `releases a recorder that cannot be prepared`() {
        phoneRecorderOf(newRecorder = { UnpreparableRecorder(application) }).record()

        assertEquals(ShadowMediaRecorder.STATE_RELEASED, shadowOf(recorders.single()).state)
    }

    @Test
    fun `starts no take when another app holds the microphone`() {
        val phone: MediaPhoneRecorder = phoneRecorderOf(newRecorder = { BusyMicrophoneRecorder(application) })

        assertFalse(phone.record())
    }

    @Test
    fun `releases a recorder whose microphone another app holds`() {
        phoneRecorderOf(newRecorder = { BusyMicrophoneRecorder(application) }).record()

        assertEquals(ShadowMediaRecorder.STATE_RELEASED, shadowOf(recorders.single()).state)
    }

    @Test
    fun `holds no take when the recorder heard nothing before Stop`() {
        val phone: MediaPhoneRecorder = phoneRecorderOf(newRecorder = { SilentRecorder(application) })
        phone.record()

        assertFalse(phone.stop())
    }

    @Test
    fun `plays the take`() {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())

        phone.play()

        val playing: ShadowMediaPlayer = shadowOf(players.single())
        assertEquals(
            listOf(DataSource.toDataSource(take.path), ShadowMediaPlayer.State.STARTED),
            listOf(playing.dataSource, playing.state),
        )
    }

    @Test
    fun `releases the player once the take has played`() {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        phone.play()

        shadowOf(players.single()).invokeCompletionListener()

        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state)
    }

    @Test
    fun `a new take stops the take playing`() {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        phone.play()

        phone.record()

        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state)
    }

    @Test
    fun `a late end of an earlier playback leaves the take playing again`() {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        phone.play()
        val earlier: MediaPlayer.OnCompletionListener? = shadowOf(players.first()).onCompletionListener
        phone.play()

        earlier?.onCompletion(players.first())
        phone.record()

        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.last()).state)
    }
}

private class UnpreparableRecorder(context: Context) : MediaRecorder(context) {

    override fun prepare() {
        throw IOException("no microphone")
    }
}

private class BusyMicrophoneRecorder(context: Context) : MediaRecorder(context) {

    // MediaRecorder.start() throws a bare RuntimeException when another app holds the microphone
    @Suppress("TooGenericExceptionThrown")
    override fun start() {
        throw RuntimeException("start failed")
    }
}

private class SilentRecorder(context: Context) : MediaRecorder(context) {

    // MediaRecorder.stop() throws a bare RuntimeException when no audio arrived before it
    @Suppress("TooGenericExceptionThrown")
    override fun stop() {
        throw RuntimeException("stop failed")
    }
}

private const val TAKE_MILLIS: Int = 2_000
