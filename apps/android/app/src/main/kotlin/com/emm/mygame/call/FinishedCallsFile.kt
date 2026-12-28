package com.emm.mygame.call

import com.emm.mygame.core.model.learning.call.FinishedCalls
import java.io.File
import java.io.IOException
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

internal class FinishedCallsFile(private val file: File, dispatcher: CoroutineDispatcher) : FinishedCalls {

    private val queue: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher.limitedParallelism(1))

    override fun add(finishedAt: Instant) {
        queue.launch { append("$FINISHED $finishedAt") }
    }

    private fun append(line: String) {
        try {
            file.appendText("\n$line\n")
        } catch (_: IOException) {
            return
        }
    }
}

private const val FINISHED: String = "finished"
