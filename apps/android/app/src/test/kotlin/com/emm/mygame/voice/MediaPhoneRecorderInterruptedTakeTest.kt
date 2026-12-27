package com.emm.mygame.voice

import android.app.Application
import android.media.MediaPlayer
import android.media.MediaRecorder
import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.TakeEnd
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.model.voice.TakeStart
import java.io.File
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowMediaRecorder
import org.robolectric.shadows.ShadowStatFs

@RunWith(RobolectricTestRunner::class)
class MediaPhoneRecorderInterruptedTakeTest {

    private val application: Application = RuntimeEnvironment.getApplication()

    private val takes: File = File(application.noBackupFilesDir, "takes")

    private val firstOfDaily: TakeName = TakeName.OfTalk(TalkTask.DailyUpdate, TalkPlace.First)

    private val homeFrame: TakeName = TakeName.OfFrame("This is my home.")

    private var endedCount: Int = 0

    private fun TestScope.phoneWith(recorder: MediaRecorder): MediaPhoneRecorder = MediaPhoneRecorder(
        context = application,
        hold = MicrophoneHold(),
        newRecorder = { recorder },
        newPlayer = ::MediaPlayer,
        dispatcher = StandardTestDispatcher(testScheduler),
        lengthOf = { 12.seconds },
    )

    private suspend fun MediaPhoneRecorder.starts(take: TakeName): TakeStart =
        record(take, longest = 60.seconds, onEnded = { endedCount += 1 })

    private fun takeNames(): Set<String> = takes.walk().filter(File::isFile).map(File::getName).toSet()

    @Test
    fun `a take whose microphone the system silences is told at once, and is cut`() = runTest {
        val recorder = WatchedRecorder(application, startsSilenced = false)
        val phone: MediaPhoneRecorder = phoneWith(recorder)
        phone.starts(firstOfDaily)

        recorder.tellSilenced(true)
        val endedOnSilence: Int = endedCount

        assertEquals(listOf(1, TakeEnd.Cut, emptySet<String>()), listOf(endedOnSilence, phone.stop(), takeNames()))
    }

    @Test
    fun `a take silenced for a while is cut, even with the microphone back at its end`() = runTest {
        val recorder = WatchedRecorder(application, startsSilenced = false)
        val phone: MediaPhoneRecorder = phoneWith(recorder)
        phone.starts(firstOfDaily)

        recorder.tellSilenced(true)
        recorder.tellSilenced(false)

        assertEquals(TakeEnd.Cut to emptySet<String>(), phone.stop() to takeNames())
    }

    @Test
    fun `a quiet take that the system did not silence is kept`() = runTest {
        val recorder = WatchedRecorder(application, startsSilenced = false)
        val phone: MediaPhoneRecorder = phoneWith(recorder)
        phone.starts(firstOfDaily)

        recorder.tellSilenced(false)

        assertEquals(0 to TakeEnd.Kept(12.seconds), endedCount to phone.stop())
    }

    @Test
    fun `a talk's take that starts silenced does not start, and leaves no sound on disk`() = runTest {
        val recorder = WatchedRecorder(application, startsSilenced = true)

        val start: TakeStart = phoneWith(recorder).starts(firstOfDaily)

        assertEquals(listOf(TakeStart.MicrophoneBusy, 0, emptySet<String>()), listOf(start, endedCount, takeNames()))
        assertEquals(ShadowMediaRecorder.STATE_RELEASED, shadowOf(recorder).state)
    }

    @Test
    fun `a talk's take starts when the system never says whether it hears`() = runTest {
        assertEquals(TakeStart.Started, phoneWith(WatchedRecorder(application)).starts(firstOfDaily))
    }

    @Test
    fun `a talk's take is watched only while it records`() = runTest {
        val recorder = WatchedRecorder(application, startsSilenced = false)
        val phone: MediaPhoneRecorder = phoneWith(recorder)
        phone.starts(firstOfDaily)
        val isWatchedWhileRecording: Boolean = recorder.isWatched

        phone.stop()

        assertEquals(true to false, isWatchedWhileRecording to recorder.isWatched)
    }

    @Test
    fun `a dropped take is watched no more`() = runTest {
        val recorder = WatchedRecorder(application, startsSilenced = false)
        val phone: MediaPhoneRecorder = phoneWith(recorder)
        phone.starts(firstOfDaily)

        phone.dropTake()

        assertFalse("a dropped take is still watched", recorder.isWatched)
    }

    @Test
    fun `a frame's take that the system silences keeps what it holds`() = runTest {
        val recorder = WatchedRecorder(application, startsSilenced = true)
        val phone: MediaPhoneRecorder = phoneWith(recorder)
        val start: TakeStart = phone.starts(homeFrame)

        recorder.tellSilenced(true)

        assertEquals(listOf(TakeStart.Started, 0, TakeEnd.Kept(12.seconds)), listOf(start, endedCount, phone.stop()))
    }

    @Test
    fun `a talk's take that fails, as on a full disk, is cut and leaves no sound on disk`() = runTest {
        val recorder = WatchedRecorder(application, startsSilenced = false)
        val phone: MediaPhoneRecorder = phoneWith(recorder)
        phone.starts(firstOfDaily)

        shadowOf(recorder).errorListener.onError(recorder, MediaRecorder.MEDIA_RECORDER_ERROR_UNKNOWN, IO_ERROR)

        assertEquals(listOf(1, TakeEnd.Cut, emptySet<String>()), listOf(endedCount, phone.stop(), takeNames()))
    }

    @Test
    fun `the free room is read where the takes are written`() = runTest {
        ShadowStatFs.registerStats(application.noBackupFilesDir, 100, 9, 7)

        assertEquals(7L * ShadowStatFs.BLOCK_SIZE, phoneWith(WatchedRecorder(application)).freeBytes())
    }

    private companion object {
        const val IO_ERROR: Int = -1004
    }
}
