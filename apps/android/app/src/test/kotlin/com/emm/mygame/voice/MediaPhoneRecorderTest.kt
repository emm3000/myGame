package com.emm.mygame.voice

import android.Manifest
import android.app.Application
import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import com.emm.mygame.Destination
import com.emm.mygame.navigation.NavigationLinks
import com.emm.mygame.navigation.Navigator
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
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

    private val takes: File = File(application.noBackupFilesDir, "takes")

    private val homeTake: File = File(takes, HOME_TAKE_NAME)

    private val recorders: MutableList<MediaRecorder> = mutableListOf()

    private val players: MutableList<MediaPlayer> = mutableListOf()

    @Before
    fun knowTheTake() {
        ShadowMediaPlayer.addMediaInfo(
            DataSource.toDataSource(homeTake.path),
            ShadowMediaPlayer.MediaInfo(TAKE_MILLIS, 0),
        )
    }

    private fun phoneRecorderOf(
        newRecorder: () -> MediaRecorder = { HearingRecorder(application) },
        diskDispatcher: TestDispatcher = UnconfinedTestDispatcher(),
    ): MediaPhoneRecorder = MediaPhoneRecorder(
        context = application,
        newRecorder = { newRecorder().also(recorders::add) },
        newPlayer = { MediaPlayer().also(players::add) },
        disk = CoroutineScope(diskDispatcher),
    )

    private fun heldTakeOf(phone: MediaPhoneRecorder, frame: String = HOME_FRAME): MediaPhoneRecorder {
        phone.record(frame, onLongestReached = {})
        phone.stop()
        return phone
    }

    private fun takeNames(): List<String> = takes.list().orEmpty().sorted()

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
    fun `records the microphone at 44100 Hz and 64000 bits per second`() {
        phoneRecorderOf().record(HOME_FRAME, onLongestReached = {})

        val recording: ShadowMediaRecorder = shadowOf(recorders.single())
        assertEquals(
            listOf(MediaRecorder.AudioSource.MIC, 44_100, 64_000, ShadowMediaRecorder.STATE_RECORDING),
            listOf(
                recording.audioSource,
                recording.audioSamplingRate,
                recording.audioEncodingBitRate,
                recording.state,
            ),
        )
    }

    @Test
    fun `keeps one take per frame out of the phone's backup`() {
        val phone: MediaPhoneRecorder = phoneRecorderOf()

        heldTakeOf(heldTakeOf(heldTakeOf(phone), WATER_FRAME))

        assertEquals(listOf(WATER_TAKE_NAME, HOME_TAKE_NAME), takeNames())
    }

    @Test
    fun `holds a take only for the frame it was recorded on`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())

        assertEquals(listOf(true, false), listOf(phone.holdsTake(HOME_FRAME), phone.holdsTake(WATER_FRAME)))
    }

    @Test
    fun `holds its takes after the app is opened again`() = runTest {
        heldTakeOf(phoneRecorderOf())

        assertTrue(phoneRecorderOf().holdsTake(HOME_FRAME))
    }

    @Test
    fun `limits a take to 15 seconds`() {
        phoneRecorderOf().record(HOME_FRAME, onLongestReached = {})

        assertEquals(15_000, shadowOf(recorders.single()).maxDuration)
    }

    @Test
    fun `tells when the take recording reaches its longest`() {
        var longestCount: Int = 0
        phoneRecorderOf().record(HOME_FRAME, onLongestReached = { longestCount += 1 })

        reachLongest(recorders.single())

        assertEquals(1, longestCount)
    }

    @Test
    fun `tells nothing when a take already stopped reaches its longest`() {
        var longestCount: Int = 0
        val phone: MediaPhoneRecorder = phoneRecorderOf()
        phone.record(HOME_FRAME, onLongestReached = { longestCount += 1 })
        val stopped: MediaRecorder = recorders.single()
        val listener: MediaRecorder.OnInfoListener? = shadowOf(stopped).infoListener
        phone.stop()

        listener?.onInfo(stopped, MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED, 0)

        assertEquals(0, longestCount)
    }

    @Test
    fun `a take that cannot start leaves the frame's earlier take as it was`() {
        heldTakeOf(phoneRecorderOf())
        homeTake.writeText(EARLIER_TAKE)

        phoneRecorderOf(newRecorder = { BusyMicrophoneRecorder(application) }).record(HOME_FRAME, onLongestReached = {})

        assertEquals(EARLIER_TAKE, homeTake.readText())
    }

    @Test
    fun `a take that heard nothing leaves the frame's earlier take as it was`() {
        heldTakeOf(phoneRecorderOf())
        homeTake.writeText(EARLIER_TAKE)

        heldTakeOf(phoneRecorderOf(newRecorder = { SilentRecorder(application) }))

        assertEquals(EARLIER_TAKE, homeTake.readText())
    }

    @Test
    fun `deletes every take`() {
        val phone: MediaPhoneRecorder = heldTakeOf(heldTakeOf(phoneRecorderOf()), WATER_FRAME)

        phone.deleteTakes()

        assertEquals(emptyList<String>(), takeNames())
    }

    @Test
    fun `reads no take on the caller's thread`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf(diskDispatcher = StandardTestDispatcher()))

        val read: Deferred<Boolean> =
            backgroundScope.async(start = CoroutineStart.UNDISPATCHED) { phone.holdsTake(HOME_FRAME) }

        assertFalse("the take was read before the disk ran", read.isCompleted)
    }

    @Test
    fun `deletes no take on the caller's thread`() {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf(diskDispatcher = StandardTestDispatcher()))

        phone.deleteTakes()

        assertEquals(listOf(HOME_TAKE_NAME), takeNames())
    }

    @Test
    fun `signing out leaves no take on disk`() = runTest {
        val phone: MediaPhoneRecorder =
            heldTakeOf(phoneRecorderOf(diskDispatcher = StandardTestDispatcher(testScheduler)))
        val navigator = Navigator(mutableListOf(Destination.Today), NavigationLinks(), phone)

        navigator.signedOut(isSessionEnded = false)
        runCurrent()

        assertEquals(emptyList<String>(), takeNames())
    }

    @Test
    fun `deletes the take still recording with the others`() {
        val phone: MediaPhoneRecorder = phoneRecorderOf()
        phone.record(HOME_FRAME, onLongestReached = {})

        phone.deleteTakes()
        phone.stop()

        assertEquals(emptyList<String>(), takeNames())
    }

    @Test
    fun `stops the take playing when the takes are deleted`() {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        phone.play(HOME_FRAME)

        phone.deleteTakes()

        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state)
    }

    @Test
    fun `releases the recorder once the take is stopped`() {
        heldTakeOf(phoneRecorderOf())

        assertEquals(ShadowMediaRecorder.STATE_RELEASED, shadowOf(recorders.single()).state)
    }

    @Test
    fun `holds a take once it is stopped`() {
        val phone: MediaPhoneRecorder = phoneRecorderOf()
        phone.record(HOME_FRAME, onLongestReached = {})

        assertTrue(phone.stop())
    }

    @Test
    fun `starts no take when the recorder cannot be prepared`() {
        val phone: MediaPhoneRecorder = phoneRecorderOf(newRecorder = { UnpreparableRecorder(application) })

        assertFalse(phone.record(HOME_FRAME, onLongestReached = {}))
    }

    @Test
    fun `releases a recorder that cannot be prepared`() {
        phoneRecorderOf(newRecorder = { UnpreparableRecorder(application) }).record(HOME_FRAME, onLongestReached = {})

        assertEquals(ShadowMediaRecorder.STATE_RELEASED, shadowOf(recorders.single()).state)
    }

    @Test
    fun `starts no take when another app holds the microphone`() {
        val phone: MediaPhoneRecorder = phoneRecorderOf(newRecorder = { BusyMicrophoneRecorder(application) })

        assertFalse(phone.record(HOME_FRAME, onLongestReached = {}))
    }

    @Test
    fun `releases a recorder whose microphone another app holds`() {
        phoneRecorderOf(newRecorder = { BusyMicrophoneRecorder(application) }).record(HOME_FRAME, onLongestReached = {})

        assertEquals(ShadowMediaRecorder.STATE_RELEASED, shadowOf(recorders.single()).state)
    }

    @Test
    fun `holds no take when the recorder heard nothing before Stop`() {
        val phone: MediaPhoneRecorder = phoneRecorderOf(newRecorder = { SilentRecorder(application) })
        phone.record(HOME_FRAME, onLongestReached = {})

        assertFalse(phone.stop())
    }

    @Test
    fun `plays the take`() {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())

        phone.play(HOME_FRAME)

        val playing: ShadowMediaPlayer = shadowOf(players.single())
        assertEquals(
            listOf(DataSource.toDataSource(homeTake.path), ShadowMediaPlayer.State.STARTED),
            listOf(playing.dataSource, playing.state),
        )
    }

    @Test
    fun `releases the player once the take has played`() {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        phone.play(HOME_FRAME)

        shadowOf(players.single()).invokeCompletionListener()

        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state)
    }

    @Test
    fun `a new take stops the take playing`() {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        phone.play(HOME_FRAME)

        phone.record(HOME_FRAME, onLongestReached = {})

        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state)
    }

    @Test
    fun `a late end of an earlier playback leaves the take playing again`() {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        phone.play(HOME_FRAME)
        val earlier: MediaPlayer.OnCompletionListener? = shadowOf(players.first()).onCompletionListener
        phone.play(HOME_FRAME)

        earlier?.onCompletion(players.first())
        phone.record(HOME_FRAME, onLongestReached = {})

        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.last()).state)
    }
}

private fun reachLongest(recorder: MediaRecorder) {
    shadowOf(recorder).infoListener?.onInfo(recorder, MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED, 0)
}

private open class HearingRecorder(context: Context) : MediaRecorder(context) {

    override fun start() {
        super.start()
        File(shadowOf(this).outputPath).writeText("heard")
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

private class SilentRecorder(context: Context) : HearingRecorder(context) {

    // MediaRecorder.stop() throws a bare RuntimeException when no audio arrived before it
    @Suppress("TooGenericExceptionThrown")
    override fun stop() {
        throw RuntimeException("stop failed")
    }
}

private const val TAKE_MILLIS: Int = 2_000

private const val HOME_FRAME: String = "This is my home."

private const val HOME_TAKE_NAME: String = "51e396085ae62ea1dd90979d21148c5f8cad7a1a9c5697bfe5a879d4a3dbfd7d.m4a"

private const val WATER_FRAME: String = "I drink water."

private const val WATER_TAKE_NAME: String = "4e3c12d2882c720984510d3594dd79f4ecb86251b459f9aec009894c30b7a3c6.m4a"

private const val EARLIER_TAKE: String = "earlier"
