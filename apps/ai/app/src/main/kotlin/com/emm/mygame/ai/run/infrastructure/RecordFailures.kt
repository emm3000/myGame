package com.emm.mygame.ai.run.infrastructure

import com.emm.mygame.ai.run.domain.RunFailure
import java.io.IOException
import java.nio.file.FileAlreadyExistsException

class RecordFailures(
    val unwritable: (file: String, reason: String) -> RunFailure,
    val directoryReasonOf: (IOException) -> String,
)

val runRecordFailures: RecordFailures = RecordFailures(RunFailure::RecordUnwritable) { exception: IOException ->
    "cannot make the directory: ${exception.javaClass.simpleName}"
}

internal fun writingReasonOf(exception: IOException): String =
    if (exception is FileAlreadyExistsException) "already exists" else "cannot write: ${exception.javaClass.simpleName}"
