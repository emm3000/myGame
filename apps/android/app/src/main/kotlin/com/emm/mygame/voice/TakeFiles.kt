package com.emm.mygame.voice

import android.os.StatFs
import com.emm.mygame.core.model.voice.TakeName
import java.io.File
import java.security.MessageDigest

internal class TakeFiles(private val privateDirectory: File) {

    private val directory: File = File(privateDirectory, "takes")

    val unfinished: File = File(directory, "unfinished.m4a")

    val freeBytes: Long
        get() = StatFs(privateDirectory.path).availableBytes

    fun of(take: TakeName): File = File(directory, "${fileNameOf(take)}.m4a")

    fun prepare() {
        directory.mkdirs()
    }

    fun deleteAll() {
        directory.listFiles().orEmpty().forEach(File::delete)
    }
}

private fun fileNameOf(take: TakeName): String = when (take) {
    is TakeName.OfFrame -> sha256Of(take.frame)
    is TakeName.OfTalk -> "talk-${take.task.name}-${take.place.name}"
}

private fun sha256Of(frame: String): String =
    MessageDigest.getInstance("SHA-256").digest(frame.encodeToByteArray()).toHexString()
