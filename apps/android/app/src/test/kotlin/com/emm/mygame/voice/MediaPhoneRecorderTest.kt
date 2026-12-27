package com.emm.mygame.voice

import android.Manifest
import android.app.Application
import android.media.MediaPlayer
import android.media.MediaRecorder
import com.emm.mygame.Destination
import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.TakeEnd
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.model.voice.TakeStart
import com.emm.mygame.navigation.NavigationLinks
import com.emm.mygame.navigation.Navigator
import java.io.File
import java.io.IOException
import kotlin.coroutines.CoroutineContext
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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

    private fun TestScope.phoneRecorderOf(
        newRecorder: () -> MediaRecorder = { HearingRecorder(application) },
        dispatcher: CoroutineDispatcher = StandardTestDispatcher(testScheduler),
    ): MediaPhoneRecorder = MediaPhoneRecorder(
        context = application,
        hold = MicrophoneHold(),
        newRecorder = { newRecorder().also(recorders::add) },
        newPlayer = { MediaPlayer().also(players::add) },
        dispatcher = dispatcher,
        lengthOf = { 2.seconds },
    )

    private suspend fun heldTakeOf(phone: MediaPhoneRecorder, frame: TakeName = homeFrame): MediaPhoneRecorder {
        phone.record(frame, longest = 15.seconds, onEnded = {})
        phone.stop()
        return phone
    }

    private suspend fun TestScope.playingHome(): MediaPhoneRecorder {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        phone.play(homeFrame)
        runCurrent()
        return phone
    }

    private fun <T> TestScope.asked(ask: suspend () -> T): Deferred<T> =
        backgroundScope.async(start = CoroutineStart.UNDISPATCHED) { ask() }

    private fun stateOfTake(): Int = shadowOf(recorders.single()).state

    private fun takeNames(): List<String> = takes.list().orEmpty().sorted()

    @Test
    fun `is not allowed to record before the player grants the microphone`() = runTest {
        assertFalse(phoneRecorderOf().isAllowed)
    }

    @Test
    fun `is allowed to record once the player grants the microphone`() = runTest {
        shadowOf(application).grantPermissions(Manifest.permission.RECORD_AUDIO)

        assertTrue(phoneRecorderOf().isAllowed)
    }

    @Test
    fun `records the microphone at 44100 Hz and 64000 bits per second`() = runTest {
        phoneRecorderOf().record(homeFrame, longest = 15.seconds, onEnded = {})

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
    fun `keeps one take per frame out of the phone's backup`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorderOf()

        heldTakeOf(heldTakeOf(heldTakeOf(phone), waterFrame))

        assertEquals(listOf(WATER_TAKE_NAME, HOME_TAKE_NAME), takeNames())
    }

    @Test
    fun `holds a take only for the frame it was recorded on`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())

        assertEquals(listOf(true, false), listOf(phone.holdsTake(homeFrame), phone.holdsTake(waterFrame)))
    }

    @Test
    fun `holds its takes after the app is opened again`() = runTest {
        heldTakeOf(phoneRecorderOf())

        assertTrue(phoneRecorderOf().holdsTake(homeFrame))
    }

    @Test
    fun `a take ends at the longest it was started with`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorderOf()

        phone.record(homeFrame, longest = 60.seconds, onEnded = {})
        phone.stop()
        phone.record(homeFrame, longest = 45.seconds, onEnded = {})

        assertEquals(listOf(60_000, 45_000), recorders.map { shadowOf(it).maxDuration })
    }

    @Test
    fun `a take that cannot start leaves the frame's earlier take as it was`() = runTest {
        heldTakeOf(phoneRecorderOf())
        homeTake.writeText(EARLIER_TAKE)
        val phone: MediaPhoneRecorder = phoneRecorderOf(newRecorder = { BusyMicrophoneRecorder(application) })

        phone.record(homeFrame, longest = 15.seconds, onEnded = {})

        assertEquals(EARLIER_TAKE, homeTake.readText())
    }

    @Test
    fun `a take that heard nothing leaves the frame's earlier take as it was`() = runTest {
        heldTakeOf(phoneRecorderOf())
        homeTake.writeText(EARLIER_TAKE)

        heldTakeOf(phoneRecorderOf(newRecorder = { SilentRecorder(application) }))

        assertEquals(EARLIER_TAKE, homeTake.readText())
    }

    @Test
    fun `deletes every take`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(heldTakeOf(phoneRecorderOf()), waterFrame)

        phone.deleteTakes()
        runCurrent()

        assertEquals(emptyList<String>(), takeNames())
    }

    @Test
    fun `reads no take on the caller's thread`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())

        val read: Deferred<Boolean> = asked { phone.holdsTake(homeFrame) }

        assertFalse("the take was read before the queue ran", read.isCompleted)
    }

    @Test
    fun `starts no take on the caller's thread`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorderOf()

        asked { phone.record(homeFrame, longest = 15.seconds, onEnded = {}) }

        assertEquals(emptyList<MediaRecorder>(), recorders)
    }

    @Test
    fun `ends no take on the caller's thread`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorderOf()
        phone.record(homeFrame, longest = 15.seconds, onEnded = {})

        asked { phone.stop() }

        assertEquals(ShadowMediaRecorder.STATE_RECORDING, shadowOf(recorders.single()).state)
    }

    @Test
    fun `plays no take on the caller's thread`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())

        phone.play(homeFrame)

        assertEquals(emptyList<MediaPlayer>(), players)
    }

    @Test
    fun `deletes no take on the caller's thread`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())

        phone.deleteTakes()

        assertEquals(listOf(HOME_TAKE_NAME), takeNames())
    }

    @Test
    fun `a lookup asked after a deletion finds no take on a parallel dispatcher`() = runTest {
        heldTakeOf(phoneRecorderOf())
        val parallel = NewestFirstDispatcher()
        val phone: MediaPhoneRecorder = phoneRecorderOf(dispatcher = parallel)

        phone.deleteTakes()
        val read: Deferred<Boolean> = asked { phone.holdsTake(homeFrame) }
        parallel.runAll()

        assertFalse("the lookup overtook the deletion", read.await())
    }

    @Test
    fun `keeps a take whose caller is gone before its file is written`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorderOf()
        phone.record(homeFrame, longest = 15.seconds, onEnded = {})

        asked { phone.stop() }.cancel()
        runCurrent()

        assertEquals(listOf(HOME_TAKE_NAME), takeNames())
    }

    @Test
    fun `a take still finishing when the takes are deleted is never kept`() = runTest {
        val parallel = NewestFirstDispatcher()
        var signOut: () -> Unit = {}
        val phone: MediaPhoneRecorder = phoneRecorderOf(
            newRecorder = { SlowlyFinishingRecorder(application, whileFinishing = { signOut() }) },
            dispatcher = parallel,
        )
        signOut = {
            phone.deleteTakes()
            parallel.runAll()
        }
        asked { phone.record(homeFrame, longest = 15.seconds, onEnded = {}) }
        parallel.runAll()

        asked { phone.stop() }
        parallel.runAll()

        assertEquals(emptyList<String>(), takeNames())
    }

    @Test
    fun `a dropped take releases the microphone`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorderOf()
        phone.record(homeFrame, longest = 15.seconds, onEnded = {})

        phone.dropTake()
        runCurrent()

        assertEquals(ShadowMediaRecorder.STATE_RELEASED, stateOfTake())
    }

    @Test
    fun `a dropped take leaves nothing on disk`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorderOf()
        phone.record(homeFrame, longest = 15.seconds, onEnded = {})

        phone.dropTake()
        runCurrent()

        assertEquals(emptyList<String>(), takeNames())
    }

    @Test
    fun `signing out leaves no take on disk`() = runTest {
        val phone: MediaPhoneRecorder =
            heldTakeOf(phoneRecorderOf())
        val navigator = Navigator(mutableListOf(Destination.Home), NavigationLinks(), phone)

        navigator.signedOut(isSessionEnded = false)
        runCurrent()

        assertEquals(emptyList<String>(), takeNames())
    }

    @Test
    fun `deletes the take still recording with the others`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorderOf()
        phone.record(homeFrame, longest = 15.seconds, onEnded = {})

        phone.deleteTakes()
        runCurrent()
        phone.stop()

        assertEquals(emptyList<String>(), takeNames())
    }

    @Test
    fun `stops the take playing when the takes are deleted`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        phone.play(homeFrame)
        runCurrent()

        phone.deleteTakes()
        runCurrent()

        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state)
    }

    @Test
    fun `releases the recorder once the take is stopped`() = runTest {
        heldTakeOf(phoneRecorderOf())

        assertEquals(ShadowMediaRecorder.STATE_RELEASED, shadowOf(recorders.single()).state)
    }

    @Test
    fun `holds a take once it is stopped`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorderOf()
        phone.record(homeFrame, longest = 15.seconds, onEnded = {})

        assertEquals(TakeEnd.Kept(2.seconds), phone.stop())
    }

    @Test
    fun `a take whose file cannot be written fails, and blames no other app`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorderOf(newRecorder = { UnpreparableRecorder(application) })

        assertEquals(TakeStart.Failed, phone.record(homeFrame, longest = 15.seconds, onEnded = {}))
    }

    @Test
    fun `releases a recorder that cannot be prepared`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorderOf(newRecorder = { UnpreparableRecorder(application) })

        phone.record(homeFrame, longest = 15.seconds, onEnded = {})

        assertEquals(ShadowMediaRecorder.STATE_RELEASED, shadowOf(recorders.single()).state)
    }

    @Test
    fun `starts no take when another app holds the microphone`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorderOf(newRecorder = { BusyMicrophoneRecorder(application) })

        assertEquals(TakeStart.MicrophoneBusy, phone.record(homeFrame, longest = 15.seconds, onEnded = {}))
    }

    @Test
    fun `releases a recorder whose microphone another app holds`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorderOf(newRecorder = { BusyMicrophoneRecorder(application) })

        phone.record(homeFrame, longest = 15.seconds, onEnded = {})

        assertEquals(ShadowMediaRecorder.STATE_RELEASED, shadowOf(recorders.single()).state)
    }

    @Test
    fun `holds no take when the recorder heard nothing before Stop`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorderOf(newRecorder = { SilentRecorder(application) })
        phone.record(homeFrame, longest = 15.seconds, onEnded = {})

        assertEquals(TakeEnd.Cut, phone.stop())
    }

    @Test
    fun `plays the take`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())

        phone.play(homeFrame)
        runCurrent()

        val playing: ShadowMediaPlayer = shadowOf(players.single())
        assertEquals(
            listOf(DataSource.toDataSource(homeTake.path), ShadowMediaPlayer.State.STARTED),
            listOf(playing.dataSource, playing.state),
        )
    }

    @Test
    fun `releases the player once the take has played`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        phone.play(homeFrame)
        runCurrent()

        shadowOf(players.single()).invokeCompletionListener()
        runCurrent()

        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state)
    }

    @Test
    fun `a playback that is still the latest stops`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        val latest: PhoneSound = phone.play(homeFrame)
        runCurrent()

        latest.stopIfLatest()
        runCurrent()

        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state)
    }

    @Test
    fun `a playback another one followed leaves the later one playing`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        val earlier: PhoneSound = phone.play(homeFrame)
        phone.play(homeFrame)
        runCurrent()

        earlier.stopIfLatest()
        runCurrent()

        assertEquals(ShadowMediaPlayer.State.STARTED, shadowOf(players.last()).state)
    }

    @Test
    fun `a new take stops the take playing`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        phone.play(homeFrame)
        runCurrent()

        phone.record(homeFrame, longest = 15.seconds, onEnded = {})

        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state)
    }

    @Test
    fun `a late end of an earlier playback leaves the take playing again`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        phone.play(homeFrame)
        runCurrent()
        val earlier: MediaPlayer.OnCompletionListener? = shadowOf(players.first()).onCompletionListener
        phone.play(homeFrame)
        runCurrent()

        earlier?.onCompletion(players.first())
        runCurrent()
        phone.record(homeFrame, longest = 15.seconds, onEnded = {})

        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.last()).state)
    }

    @Test
    fun `a take's start turns its mark on`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())

        phone.play(homeFrame)
        val isSoundingAtTap: Boolean = phone.isSounding.value
        runCurrent()

        assertEquals(listOf(false, true), listOf(isSoundingAtTap, phone.isSounding.value))
    }

    @Test
    fun `a take's end turns its mark off`() = runTest {
        val phone: MediaPhoneRecorder = playingHome()

        shadowOf(players.single()).invokeCompletionListener()
        runCurrent()

        assertFalse("the mark is on", phone.isSounding.value)
    }

    @Test
    fun `a take's error turns its mark off`() = runTest {
        val phone: MediaPhoneRecorder = playingHome()

        shadowOf(players.single()).invokeErrorListener(MediaPlayer.MEDIA_ERROR_UNKNOWN, 0)
        runCurrent()

        assertFalse("the mark is on", phone.isSounding.value)
    }

    @Test
    fun `a take that fails to start turns the mark off`() = runTest {
        val phone: MediaPhoneRecorder = playingHome()
        ShadowMediaPlayer.addException(DataSource.toDataSource(homeTake.path), IOException("unreadable take"))

        phone.play(homeFrame)
        runCurrent()

        assertFalse("the mark is on", phone.isSounding.value)
    }

    @Test
    fun `stopping the take turns its mark off before the queue runs`() = runTest {
        val phone: MediaPhoneRecorder = playingHome()

        phone.stopPlaying()

        assertFalse("the mark is on", phone.isSounding.value)
    }

    @Test
    fun `a take stopped before it starts never turns its mark on`() = runTest {
        val phone: MediaPhoneRecorder = heldTakeOf(phoneRecorderOf())
        val marks: MutableList<Boolean> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { phone.isSounding.collect(marks::add) }

        phone.play(homeFrame)
        phone.stopPlaying()
        runCurrent()

        assertEquals(listOf(false), marks)
    }

    @Test
    fun `a late end of an earlier playback leaves the mark of the take playing again`() = runTest {
        val phone: MediaPhoneRecorder = playingHome()
        val earlier: MediaPlayer.OnCompletionListener? = shadowOf(players.first()).onCompletionListener
        phone.play(homeFrame)
        runCurrent()

        earlier?.onCompletion(players.first())
        runCurrent()

        assertTrue("the mark is off", phone.isSounding.value)
    }

    @Test
    fun `a new take turns the mark of the take playing off`() = runTest {
        val phone: MediaPhoneRecorder = playingHome()

        phone.record(homeFrame, longest = 15.seconds, onEnded = {})

        assertFalse("the mark is on", phone.isSounding.value)
    }

    @Test
    fun `deleting the takes turns the mark of the take playing off`() = runTest {
        val phone: MediaPhoneRecorder = playingHome()

        phone.deleteTakes()
        runCurrent()

        assertFalse("the mark is on", phone.isSounding.value)
    }
}

private class NewestFirstDispatcher : CoroutineDispatcher() {

    private val waiting: ArrayDeque<Runnable> = ArrayDeque()

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        waiting += block
    }

    fun runAll() {
        while (waiting.isNotEmpty()) waiting.removeLast().run()
    }
}

private const val TAKE_MILLIS: Int = 2_000

private val homeFrame: TakeName = TakeName.OfFrame("This is my home.")

private const val HOME_TAKE_NAME: String = "51e396085ae62ea1dd90979d21148c5f8cad7a1a9c5697bfe5a879d4a3dbfd7d.m4a"

private val waterFrame: TakeName = TakeName.OfFrame("I drink water.")

private const val WATER_TAKE_NAME: String = "4e3c12d2882c720984510d3594dd79f4ecb86251b459f9aec009894c30b7a3c6.m4a"

private const val EARLIER_TAKE: String = "earlier"
