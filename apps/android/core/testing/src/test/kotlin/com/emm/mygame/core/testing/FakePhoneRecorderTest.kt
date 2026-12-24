package com.emm.mygame.core.testing

import com.emm.mygame.core.model.voice.TakeName
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FakePhoneRecorderTest {

    private val askedWhileResuming: TakeName = TakeName.OfFrame("asked while resuming")

    private val alreadyWaiting: TakeName = TakeName.OfFrame("already waiting")

    @Test
    fun `work asked for while the queue resumes runs after the work already waiting`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        recorder.holdTake(askedWhileResuming)
        recorder.holdTake(alreadyWaiting)
        recorder.pauseQueue()
        launch(UnconfinedTestDispatcher(testScheduler), CoroutineStart.UNDISPATCHED) {
            recorder.holdsTake(askedWhileResuming)
            recorder.play(askedWhileResuming)
        }
        recorder.play(alreadyWaiting)

        recorder.resumeQueue()

        assertEquals(listOf(2, 1), recorder.played)
    }

    @Test
    fun `tells the longest of each take it was asked for`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

        recorder.record(TakeName.OfFrame("first frame"), longest = 60.seconds, onEnded = {})
        recorder.record(TakeName.OfFrame("second frame"), longest = 45.seconds, onEnded = {})

        assertEquals(listOf(60.seconds, 45.seconds), recorder.longests)
    }
}
