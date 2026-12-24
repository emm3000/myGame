package com.emm.mygame.talk

import com.emm.mygame.core.model.learning.talk.FinishedTalks
import com.emm.mygame.core.model.learning.talk.TalkLog
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.learning.talk.taskAfter
import java.io.File
import java.io.IOException
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

internal class FinishedTalksFile(private val file: File, dispatcher: CoroutineDispatcher) : FinishedTalks {

    private val queue: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher.limitedParallelism(1))

    override fun startPeriod(at: Instant) {
        queue.launch {
            val isStarted: Boolean = lines().any { line: String -> startOf(line) != null }
            if (!isStarted) append("$STARTED $at")
        }
    }

    override fun add(task: TalkTask, finishedAt: Instant) {
        queue.launch { append("$FINISHED ${task.name} $finishedAt") }
    }

    override suspend fun nextTask(): TalkTask = queue.async {
        taskAfter(lastFinished = lines().mapNotNull(::taskOf).lastOrNull())
    }.await()

    override suspend fun log(): TalkLog = queue.async {
        val lines: List<String> = lines()
        TalkLog(
            periodStartedAt = lines.firstNotNullOfOrNull(::startOf),
            finishedAt = lines.mapNotNull(::finishOf),
        )
    }.await()

    private fun lines(): List<String> = try {
        if (file.exists()) file.readLines() else emptyList()
    } catch (_: IOException) {
        emptyList()
    }

    private fun append(line: String) {
        try {
            file.appendText("\n$line\n")
        } catch (_: IOException) {
            return
        }
    }
}

private fun startOf(line: String): Instant? {
    val words: List<String> = line.split(' ')
    if (words.size != 2 || words.first() != STARTED) return null
    return Instant.parseOrNull(words.last())
}

private fun finishOf(line: String): Instant? {
    val words: List<String> = line.split(' ')
    if (words.size != FINISHED_WORD_COUNT || words.first() != FINISHED) return null
    return Instant.parseOrNull(words.last())
}

private fun taskOf(line: String): TalkTask? {
    if (finishOf(line) == null) return null
    return TalkTask.entries.firstOrNull { task: TalkTask -> task.name == line.split(' ')[1] }
}

private const val STARTED: String = "started"

private const val FINISHED: String = "finished"

private const val FINISHED_WORD_COUNT: Int = 3
