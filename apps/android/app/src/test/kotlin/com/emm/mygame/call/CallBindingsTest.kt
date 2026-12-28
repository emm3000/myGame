package com.emm.mygame.call

import android.app.Application
import com.emm.mygame.core.model.learning.call.FinishedCalls
import java.io.File
import kotlin.time.Instant
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.koinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class CallBindingsTest {

    @Test
    fun `a finished call is kept in a file outside any backup`() {
        val application: Application = RuntimeEnvironment.getApplication()
        val finishedCalls: FinishedCalls = koinApplication {
            androidContext(application)
            modules(callBindings)
        }.koin.get()

        finishedCalls.add(Instant.parse("2026-12-28T15:00:00Z"))

        val kept = File(application.noBackupFilesDir, "finished-calls")
        runBlocking { withTimeout(WAIT_MILLIS) { while (!kept.exists()) yield() } }
        assertTrue("nothing was kept", kept.exists())
    }

    private companion object {
        const val WAIT_MILLIS: Long = 5_000
    }
}
