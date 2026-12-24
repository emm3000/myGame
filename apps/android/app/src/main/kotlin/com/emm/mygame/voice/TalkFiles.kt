package com.emm.mygame.voice

import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.KeptTalk
import java.io.File
import kotlin.time.Duration
import kotlin.time.Instant

internal class TalkFiles(private val directory: File) {

    fun unfinishedTakeOf(task: TalkTask, place: TalkPlace): File = takeIn(unfinishedOf(task), place)

    fun keptTakeOf(task: TalkTask, place: TalkPlace): File =
        takeIn(lastWholeOf(task) ?: File(directory, "$KEPT${task.name}"), place)

    fun keep(task: TalkTask, finishedAt: Instant): Boolean {
        val finished: File = unfinishedOf(task)
        takeIn(finished, TalkPlace.Second).delete()
        val replaced: List<File> = keptOf(task)
        val kept = File(directory, "$KEPT${task.name}-${finishedAt.toEpochMilliseconds()}")
        if (!isWhole(finished) || !finished.renameTo(kept)) return false
        replaced.forEach(File::deleteRecursively)
        return true
    }

    fun lastOf(task: TalkTask, lengthOf: (File) -> Duration?): KeptTalk? {
        val last: File = lastWholeOf(task) ?: return null
        return KeptTalk(
            finishedAt = Instant.fromEpochMilliseconds(finishOf(last)),
            firstLength = lengthOf(takeIn(last, TalkPlace.First)) ?: return null,
            lastLength = lengthOf(takeIn(last, TalkPlace.Last)) ?: return null,
        )
    }

    fun deleteUnfinished() {
        val kept: List<File> = TalkTask.entries.mapNotNull(::lastWholeOf)
        filesNamed(UNFINISHED).forEach(File::deleteRecursively)
        filesNamed(KEPT).filterNot(kept::contains).forEach(File::deleteRecursively)
    }

    fun deleteKept(task: TalkTask) {
        keptOf(task).forEach(File::deleteRecursively)
    }

    private fun unfinishedOf(task: TalkTask): File = File(directory, "$UNFINISHED${task.name}")

    private fun lastWholeOf(task: TalkTask): File? = keptOf(task).lastOrNull(::isWhole)

    private fun keptOf(task: TalkTask): List<File> = filesNamed("$KEPT${task.name}-").sortedBy(::finishOf)

    private fun filesNamed(start: String): List<File> =
        directory.listFiles().orEmpty().filter { file: File -> file.name.startsWith(start) }
}

private fun takeIn(talk: File, place: TalkPlace): File = File(talk, "${place.name}.m4a")

private fun isWhole(talk: File): Boolean =
    takeIn(talk, TalkPlace.First).exists() && takeIn(talk, TalkPlace.Last).exists()

private fun finishOf(kept: File): Long = kept.name.substringAfterLast('-').toLongOrNull() ?: 0

private const val UNFINISHED: String = "talk-"

private const val KEPT: String = "kept-"
