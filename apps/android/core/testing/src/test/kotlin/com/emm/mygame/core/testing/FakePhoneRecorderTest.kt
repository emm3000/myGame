package com.emm.mygame.core.testing

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FakePhoneRecorderTest {

    @Test
    fun `work asked for while the queue resumes runs after the work already waiting`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        recorder.holdTake("asked while resuming")
        recorder.holdTake("already waiting")
        recorder.pauseQueue()
        launch(UnconfinedTestDispatcher(testScheduler), CoroutineStart.UNDISPATCHED) {
            recorder.holdsTake("asked while resuming")
            recorder.play("asked while resuming")
        }
        recorder.play("already waiting")

        recorder.resumeQueue()

        assertEquals(listOf(2, 1), recorder.played)
    }
}
