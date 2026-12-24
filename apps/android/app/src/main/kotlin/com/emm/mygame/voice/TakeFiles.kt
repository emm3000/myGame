package com.emm.mygame.voice

import android.os.StatFs
import com.emm.mygame.core.model.voice.TakeName
import java.io.File
import java.security.MessageDigest

internal class TakeFiles(private val privateDirectory: File) {

    private val directory: File = File(privateDirectory, "takes")

    val talks: TalkFiles = TalkFiles(directory)

    val unfinished: File = File(directory, "unfinished.m4a")

    val freeBytes: Long
        get() = StatFs(privateDirectory.path).availableBytes

    fun of(take: TakeName): File = when (take) {
        is TakeName.OfFrame -> File(directory, "${sha256Of(take.frame)}.m4a")
        is TakeName.OfTalk -> talks.unfinishedTakeOf(take.task, take.place)
        is TakeName.OfKeptTalk -> talks.keptTakeOf(take.task, take.place)
    }

    fun prepare() {
        directory.mkdirs()
    }

    fun nameUnfinished(take: TakeName): Boolean {
        val named: File = of(take)
        named.parentFile?.mkdirs()
        return unfinished.renameTo(named)
    }

    fun deleteAll() {
        directory.listFiles().orEmpty().forEach(File::deleteRecursively)
    }
}

private fun sha256Of(frame: String): String =
    MessageDigest.getInstance("SHA-256").digest(frame.encodeToByteArray()).toHexString()
