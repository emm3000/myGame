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
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.ShadowMediaRecorder
import org.robolectric.shadows.util.DataSource

@RunWith(RobolectricTestRunner::class)
class MediaPhoneRecorderTalkTest {

    private val application: Application = RuntimeEnvironment.getApplication()

    private val takes: File = File(application.noBackupFilesDir, "takes")

    private val recorders: MutableList<MediaRecorder> = mutableListOf()

    private val players: MutableList<MediaPlayer> = mutableListOf()

    private val frame: TakeName = TakeName.OfFrame("This is my home.")

    private val firstOfDaily: TakeName = TakeName.OfTalk(TalkTask.DailyUpdate, TalkPlace.First)

    private val lastOfDaily: TakeName = TakeName.OfTalk(TalkTask.DailyUpdate, TalkPlace.Last)

    private fun TestScope.phoneRecorder(
        newRecorder: () -> MediaRecorder = { HearingRecorder(application) },
        lengthOf: (File) -> Duration? = { 12.seconds },
    ): MediaPhoneRecorder =
        MediaPhoneRecorder(
            context = application,
            newRecorder = { newRecorder().also(recorders::add) },
            newPlayer = { MediaPlayer().also(players::add) },
            dispatcher = StandardTestDispatcher(testScheduler),
            lengthOf = lengthOf,
        )

    private suspend fun MediaPhoneRecorder.keep(vararg names: TakeName) {
        names.forEach { name: TakeName ->
            record(name, longest = 60.seconds, onEnded = {})
            stop()
        }
    }

    private fun takeNames(): Set<String> =
        takes.walk().filter(File::isFile).map { file: File -> file.relativeTo(takes).path }.toSet()

    @Test
    fun `a talk's take has a file of its own, by its task and its place`() = runTest {
        phoneRecorder().keep(firstOfDaily, lastOfDaily)

        assertEquals(setOf("talk-DailyUpdate/First.m4a", "talk-DailyUpdate/Last.m4a"), takeNames())
    }

    @Test
    fun `a kept take says how long its sound is`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorder(lengthOf = { 9_600.milliseconds })
        phone.record(firstOfDaily, longest = 60.seconds, onEnded = {})

        assertEquals(TakeEnd.Kept(9_600.milliseconds), phone.stop())
    }

    @Test
    fun `a take whose sound cannot be read is cut`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorder(lengthOf = { null })
        phone.record(firstOfDaily, longest = 60.seconds, onEnded = {})

        assertEquals(TakeEnd.Cut to emptySet<String>(), phone.stop() to takeNames())
    }

    @Test
    fun `a take whose recorder fails to stop leaves no sound on disk`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorder(newRecorder = { SilentRecorder(application) })
        phone.record(firstOfDaily, longest = 60.seconds, onEnded = {})

        assertEquals(TakeEnd.Cut to emptySet<String>(), phone.stop() to takeNames())
    }

    @Test
    fun `a take that cannot take its own name leaves no sound on disk`() = runTest {
        File(takes, "talk-DailyUpdate/First.m4a/held").mkdirs()
        val phone: MediaPhoneRecorder = phoneRecorder()
        phone.record(firstOfDaily, longest = 60.seconds, onEnded = {})

        assertEquals(TakeEnd.Cut to emptySet<String>(), phone.stop() to takeNames())
    }

    @Test
    fun `a take that cannot start leaves no sound on disk`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorder(
            newRecorder = {
                File(takes, "unfinished.m4a").writeText("prepared")
                BusyMicrophoneRecorder(application)
            },
        )

        val start: TakeStart = phone.record(firstOfDaily, longest = 60.seconds, onEnded = {})

        assertEquals(TakeStart.MicrophoneBusy to emptySet<String>(), start to takeNames())
    }

    @Test
    fun `deleting the takes of the talks leaves a frame's take`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorder()
        phone.keep(frame, firstOfDaily, lastOfDaily)

        phone.deleteUnfinished()
        runCurrent()

        assertEquals(listOf(1, true), listOf(takeNames().size, phone.holdsTake(frame)))
    }

    @Test
    fun `deleting the takes of the talks deletes what a dead process left unfinished`() = runTest {
        takes.mkdirs()
        File(takes, "unfinished.m4a").writeText("heard")

        phoneRecorder().deleteUnfinished()
        runCurrent()

        assertEquals(emptySet<String>(), takeNames())
    }

    @Test
    fun `a talk's take deleted alone leaves the others`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorder()
        phone.keep(firstOfDaily, lastOfDaily)

        phone.delete(TakeName.OfTalk(TalkTask.DailyUpdate, TalkPlace.Last))
        runCurrent()

        assertEquals(setOf("talk-DailyUpdate/First.m4a"), takeNames())
    }

    @Test
    fun `deleting a talk's take that still records releases the microphone`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorder()
        phone.record(firstOfDaily, longest = 60.seconds, onEnded = {})

        phone.deleteUnfinished()
        runCurrent()

        assertEquals(
            ShadowMediaRecorder.STATE_RELEASED to emptySet<String>(),
            shadowOf(recorders.single()).state to takeNames(),
        )
    }

    @Test
    fun `deleting the takes of the talks leaves a frame's take recording`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorder()
        phone.record(frame, longest = 15.seconds, onEnded = {})

        phone.deleteUnfinished()
        runCurrent()

        assertEquals(TakeEnd.Kept(12.seconds), phone.stop())
    }

    @Test
    fun `deleting a talk's take that plays stops it`() = runTest {
        val phone: MediaPhoneRecorder = playing(firstOfDaily, "talk-DailyUpdate/First.m4a")

        phone.deleteUnfinished()
        runCurrent()

        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state)
    }

    @Test
    fun `deleting the takes of the talks leaves a frame's take playing`() = runTest {
        val phone: MediaPhoneRecorder =
            playing(frame, "51e396085ae62ea1dd90979d21148c5f8cad7a1a9c5697bfe5a879d4a3dbfd7d.m4a")

        phone.deleteUnfinished()
        runCurrent()

        assertTrue("the frame's take stopped", phone.isSounding.value)
    }

    private suspend fun TestScope.playing(name: TakeName, fileName: String): MediaPhoneRecorder {
        ShadowMediaPlayer.addMediaInfo(
            DataSource.toDataSource(File(takes, fileName).path),
            ShadowMediaPlayer.MediaInfo(2_000, 0),
        )
        val phone: MediaPhoneRecorder = phoneRecorder()
        phone.keep(name)
        phone.play(name)
        runCurrent()
        return phone
    }
}
