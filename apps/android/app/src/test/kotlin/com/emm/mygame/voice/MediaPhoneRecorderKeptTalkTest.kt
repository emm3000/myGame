package com.emm.mygame.voice

import android.app.Application
import android.media.MediaPlayer
import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.KeptTalk
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.navigation.NavigationLinks
import com.emm.mygame.navigation.Navigator
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.util.DataSource

@RunWith(RobolectricTestRunner::class)
class MediaPhoneRecorderKeptTalkTest {

    private val application: Application = RuntimeEnvironment.getApplication()

    private val takes: File = File(application.noBackupFilesDir, "takes")

    private val players: MutableList<MediaPlayer> = mutableListOf()

    private val lastMonth: Instant = Instant.parse("2026-11-24T09:00:00Z")

    private val thisMonth: Instant = lastMonth + 30.days

    private fun TestScope.phone(): MediaPhoneRecorder = MediaPhoneRecorder(
        context = application,
        hold = MicrophoneHold(),
        newRecorder = { HearingRecorder(application) },
        newPlayer = { MediaPlayer().also(players::add) },
        dispatcher = StandardTestDispatcher(testScheduler),
        lengthOf = ::lengthWritten,
    )

    private suspend fun MediaPhoneRecorder.say(task: TalkTask, vararg heard: String) {
        TalkPlace.entries.zip(heard).forEach { (place: TalkPlace, sound: String) ->
            val take = TakeName.OfTalk(task, place)
            record(take, longest = place.longest, onEnded = {})
            stop()
            File(takes, "talk-${task.name}/${place.name}.m4a").writeText(sound)
        }
    }

    private fun folderOf(task: TalkTask, finishedAt: Instant): File =
        File(takes, "kept-${task.name}-${finishedAt.toEpochMilliseconds()}")

    private fun holdKept(task: TalkTask, finishedAt: Instant, vararg sounds: Pair<TalkPlace, String>) {
        val folder: File = folderOf(task, finishedAt)
        folder.mkdirs()
        sounds.forEach { (place: TalkPlace, sound: String) -> File(folder, "${place.name}.m4a").writeText(sound) }
    }

    private fun holdWhole(task: TalkTask, finishedAt: Instant, first: String, last: String) {
        holdKept(task, finishedAt, TalkPlace.First to first, TalkPlace.Last to last)
    }

    private fun sounds(): List<String> = takes.walk().filter(File::isFile).map(File::readText).sorted().toList()

    @Test
    fun `a finished talk keeps its first and last take and deletes the second`() = runTest {
        val phone: MediaPhoneRecorder = phone()
        phone.say(TalkTask.Bug, "58", "44", "24")

        val isKept: Boolean = phone.keep(TalkTask.Bug, thisMonth)

        assertEquals(true to listOf("24", "58"), isKept to sounds())
    }

    @Test
    fun `the next finished talk of that task replaces them`() = runTest {
        holdWhole(TalkTask.Bug, lastMonth, first = "51", last = "21")
        val phone: MediaPhoneRecorder = phone()
        phone.say(TalkTask.Bug, "58", "44", "24")

        phone.keep(TalkTask.Bug, thisMonth)

        assertEquals(listOf("24", "58"), sounds())
    }

    @Test
    fun `a talk left before its end leaves the kept ones as they were`() = runTest {
        holdWhole(TalkTask.Bug, lastMonth, first = "51", last = "21")
        val phone: MediaPhoneRecorder = phone()
        phone.say(TalkTask.Bug, "58", "44")

        phone.deleteUnfinished()

        assertEquals(KeptTalk(lastMonth, 51.seconds, 21.seconds), phone.lastOf(TalkTask.Bug))
        assertEquals(listOf("21", "51"), sounds())
    }

    @Test
    fun `six finished tasks hold 12 takes`() = runTest {
        val phone: MediaPhoneRecorder = phone()

        TalkTask.entries.forEach { task: TalkTask ->
            phone.say(task, "58", "44", "24")
            phone.keep(task, thisMonth)
        }

        assertEquals(12, sounds().size)
    }

    @Test
    fun `the last talk of a task is found after a restart, with its instant and its lengths`() = runTest {
        val phone: MediaPhoneRecorder = phone()
        phone.say(TalkTask.Bug, "58", "44", "24")
        phone.keep(TalkTask.Bug, thisMonth)

        assertEquals(
            listOf(KeptTalk(thisMonth, 58.seconds, 24.seconds), null),
            listOf(TalkTask.Bug, TalkTask.Help).map { task: TalkTask -> phone().lastOf(task) },
        )
    }

    @Test
    fun `a kept talk that lacks a take, or whose sound cannot be read, is not offered`() = runTest {
        holdKept(TalkTask.Bug, lastMonth, TalkPlace.First to "51")
        holdKept(TalkTask.Help, lastMonth, TalkPlace.Last to "21")
        holdWhole(TalkTask.Change, lastMonth, first = "51", last = "unreadable")

        assertEquals(
            listOf(null, null, null),
            listOf(TalkTask.Bug, TalkTask.Help, TalkTask.Change).map { task: TalkTask -> phone().lastOf(task) },
        )
    }

    @Test
    fun `a kept talk that lacks a take is deleted when a talk opens`() = runTest {
        holdKept(TalkTask.Bug, lastMonth, TalkPlace.First to "51")
        holdWhole(TalkTask.Help, lastMonth, first = "52", last = "22")

        phone().deleteUnfinished()
        runCurrent()

        assertEquals(listOf("22", "52"), sounds())
    }

    @Test
    fun `a death before the new talk is kept leaves the earlier one, and the next opening drops the new`() = runTest {
        holdWhole(TalkTask.Bug, lastMonth, first = "51", last = "21")
        phone().say(TalkTask.Bug, "58", "44", "24")

        val restarted: MediaPhoneRecorder = phone()
        restarted.deleteUnfinished()

        assertEquals(KeptTalk(lastMonth, 51.seconds, 21.seconds), restarted.lastOf(TalkTask.Bug))
        assertEquals(listOf("21", "51"), sounds())
    }

    @Test
    fun `a death before the earlier talk is deleted leaves the new one, and the next opening drops the earlier`() =
        runTest {
            holdWhole(TalkTask.Bug, lastMonth, first = "51", last = "21")
            holdWhole(TalkTask.Bug, thisMonth, first = "58", last = "24")

            val restarted: MediaPhoneRecorder = phone()
            val found: KeptTalk? = restarted.lastOf(TalkTask.Bug)
            restarted.deleteUnfinished()
            runCurrent()

            assertEquals(KeptTalk(thisMonth, 58.seconds, 24.seconds) to listOf("24", "58"), found to sounds())
        }

    @Test
    fun `a talk that cannot be kept leaves the earlier one as it was`() = runTest {
        holdWhole(TalkTask.Bug, lastMonth, first = "51", last = "21")
        File(folderOf(TalkTask.Bug, thisMonth), "held").mkdirs()
        val phone: MediaPhoneRecorder = phone()
        phone.say(TalkTask.Bug, "58", "44", "24")

        val isKept: Boolean = phone.keep(TalkTask.Bug, thisMonth)

        assertEquals(false to KeptTalk(lastMonth, 51.seconds, 21.seconds), isKept to phone.lastOf(TalkTask.Bug))
    }

    @Test
    fun `a talk whose takes a sign-out deleted is not kept`() = runTest {
        val phone: MediaPhoneRecorder = phone()
        phone.say(TalkTask.Bug, "58", "44", "24")
        phone.deleteTakes()

        assertEquals(false to emptyList<String>(), phone.keep(TalkTask.Bug, thisMonth) to sounds())
    }

    @Test
    fun `deleting a kept talk deletes its takes, a replaced one's too, and no other task's`() = runTest {
        holdWhole(TalkTask.Bug, lastMonth, first = "51", last = "21")
        holdWhole(TalkTask.Bug, thisMonth, first = "58", last = "24")
        holdWhole(TalkTask.Help, thisMonth, first = "52", last = "22")

        phone().deleteKept(TalkTask.Bug)
        runCurrent()

        assertEquals(listOf("22", "52"), sounds())
    }

    @Test
    fun `a sign-out deletes every kept take`() = runTest {
        TalkTask.entries.forEach { task: TalkTask -> holdWhole(task, lastMonth, first = "51", last = "21") }
        val navigator = Navigator(mutableListOf(Destination.Home), NavigationLinks(), phone())

        navigator.signedOut(isSessionEnded = false)
        runCurrent()

        assertEquals(emptyList<File>(), takes.listFiles().orEmpty().toList())
    }

    @Test
    fun `takes that an earlier version of the app left are deleted when a talk opens`() = runTest {
        takes.mkdirs()
        File(takes, "talk-DailyUpdate-First.m4a").writeText("58")

        phone().deleteUnfinished()
        runCurrent()

        assertEquals(emptyList<String>(), sounds())
    }

    @Test
    fun `a kept take plays, and deleting its talk stops it`() = runTest {
        holdWhole(TalkTask.Bug, thisMonth, first = "58", last = "24")
        val last: DataSource =
            DataSource.toDataSource(File(folderOf(TalkTask.Bug, thisMonth), "Last.m4a").path)
        ShadowMediaPlayer.addMediaInfo(last, ShadowMediaPlayer.MediaInfo(2_000, 0))
        val phone: MediaPhoneRecorder = phone()
        phone.play(TakeName.OfKeptTalk(TalkTask.Bug, TalkPlace.Last))
        runCurrent()
        val played: ShadowMediaPlayer = shadowOf(players.single())
        val isSounding: Boolean = phone.isSounding.value

        phone.deleteKept(TalkTask.Bug)
        runCurrent()

        assertEquals(
            listOf(true, last, ShadowMediaPlayer.State.END),
            listOf(isSounding, played.dataSource, played.state),
        )
    }
}

private fun lengthWritten(take: File): Duration? = when (val sound: String = take.readText()) {
    "heard" -> 12.seconds
    else -> sound.toIntOrNull()?.seconds
}
