package com.emm.mygame.talk

import com.emm.mygame.core.model.learning.talk.TalkLog
import com.emm.mygame.core.model.learning.talk.TalkTask
import java.io.File
import kotlin.time.Instant
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FinishedTalksFileTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private val file: File by lazy { File(folder.root, "talks") }

    private val firstDraw: Instant = Instant.parse("2026-12-28T09:00:00Z")

    private val secondDraw: Instant = Instant.parse("2026-12-29T09:00:00Z")

    private fun TestScope.talks(): FinishedTalksFile = FinishedTalksFile(file, StandardTestDispatcher(testScheduler))

    private fun storedLines(): List<String> =
        if (file.exists()) file.readLines().filter(String::isNotBlank) else emptyList()

    @Test
    fun `the first talk is the daily update`() = runTest {
        assertEquals(TalkTask.DailyUpdate, talks().nextTask())
    }

    @Test
    fun `the next talk is the one after the last finished, after a restart too`() = runTest {
        talks().add(TalkTask.Bug, firstDraw)
        runCurrent()

        assertEquals(TalkTask.Help, talks().nextTask())
    }

    @Test
    fun `the first task comes after the sixth`() = runTest {
        val talks: FinishedTalksFile = talks()

        talks.add(TalkTask.HardProblem, firstDraw)

        assertEquals(TalkTask.DailyUpdate, talks.nextTask())
    }

    @Test
    fun `the 30 days start once, at the first draw`() = runTest {
        talks().startPeriod(firstDraw)
        runCurrent()
        talks().startPeriod(secondDraw)
        runCurrent()

        assertEquals(listOf("started 2026-12-28T09:00:00Z"), storedLines())
    }

    @Test
    fun `each finished talk keeps its task and its instant`() = runTest {
        val talks: FinishedTalksFile = talks()

        talks.add(TalkTask.DailyUpdate, firstDraw)
        talks.add(TalkTask.DailyUpdate, secondDraw)
        runCurrent()

        assertEquals(
            listOf("finished DailyUpdate 2026-12-28T09:00:00Z", "finished DailyUpdate 2026-12-29T09:00:00Z"),
            storedLines(),
        )
    }

    @Test
    fun `a line cut short by a dead process hides neither the talks before it nor the ones after`() = runTest {
        file.writeText("\nfinished Bug 2026-12-28T09:00:00Z\nfinished He")
        val afterTheCut: TalkTask = talks().nextTask()

        talks().add(TalkTask.Change, secondDraw)
        runCurrent()

        assertEquals(listOf(TalkTask.Help, TalkTask.Yourself), listOf(afterTheCut, talks().nextTask()))
    }

    @Test
    fun `the log holds the first start and every finished talk, after a restart too`() = runTest {
        talks().startPeriod(firstDraw)
        talks().add(TalkTask.DailyUpdate, firstDraw)
        talks().add(TalkTask.Bug, secondDraw)
        runCurrent()

        assertEquals(TalkLog(periodStartedAt = firstDraw, listOf(firstDraw, secondDraw)), talks().log())
    }

    @Test
    fun `a finished line cut short by a dead process leaves the log its other talks`() = runTest {
        file.writeText("\nstarted 2026-12-28T09:00:00Z\n\nfinished Bug 2026-12-28T09:00:00Z\n\nfinished Help 2026-12-2")

        talks().add(TalkTask.Change, secondDraw)
        runCurrent()

        assertEquals(TalkLog(periodStartedAt = firstDraw, listOf(firstDraw, secondDraw)), talks().log())
    }

    @Test
    fun `the log of a phone that has drawn no talk is empty`() = runTest {
        assertEquals(TalkLog(periodStartedAt = null, finishedAt = emptyList()), talks().log())
    }

    @Test
    fun `a phone with no room for the file goes on without it`() = runTest {
        val unwritable = FinishedTalksFile(folder.root, StandardTestDispatcher(testScheduler))

        unwritable.add(TalkTask.Bug, firstDraw)
        runCurrent()

        assertEquals(TalkTask.DailyUpdate, unwritable.nextTask())
    }
}
