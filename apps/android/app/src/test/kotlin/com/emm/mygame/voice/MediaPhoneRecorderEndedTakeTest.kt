package com.emm.mygame.voice

import android.app.Application
import android.media.MediaPlayer
import android.media.MediaRecorder
import com.emm.mygame.core.model.voice.TakeName
import java.io.File
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowMediaRecorder

@RunWith(RobolectricTestRunner::class)
class MediaPhoneRecorderEndedTakeTest {

    private val application: Application = RuntimeEnvironment.getApplication()

    private val takes: File = File(application.noBackupFilesDir, "takes")

    private val recorders: MutableList<MediaRecorder> = mutableListOf()

    private fun TestScope.phoneRecorder(): MediaPhoneRecorder = MediaPhoneRecorder(
        context = application,
        hold = MicrophoneHold(),
        newRecorder = { HearingRecorder(application).also(recorders::add) },
        newPlayer = ::MediaPlayer,
        dispatcher = StandardTestDispatcher(testScheduler),
        lengthOf = { 2.seconds },
    )

    private fun TestScope.ask(ask: suspend () -> Unit) {
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { ask() }
    }

    @Test
    fun `tells when the take recording reaches its longest`() = runTest {
        var longestCount: Int = 0
        phoneRecorder().record(homeFrame, longest = 15.seconds, onEnded = { longestCount += 1 })

        reachLongest(recorders.single())

        assertEquals(1, longestCount)
    }

    @Test
    fun `tells nothing when a take already stopped reaches its longest`() = runTest {
        var longestCount: Int = 0
        val phone: MediaPhoneRecorder = phoneRecorder()
        phone.record(homeFrame, longest = 15.seconds, onEnded = { longestCount += 1 })
        val stopped: MediaRecorder = recorders.single()
        val listener: MediaRecorder.OnInfoListener? = shadowOf(stopped).infoListener
        phone.stop()

        listener?.onInfo(stopped, MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED, 0)

        assertEquals(0, longestCount)
    }

    @Test
    fun `a recorder error ends the take, releases the microphone and puts Record back`() = runTest {
        var endedCount: Int = 0
        phoneRecorder().record(homeFrame, longest = 15.seconds, onEnded = { endedCount += 1 })

        failRecording(recorders.single())
        runCurrent()

        assertEquals(
            listOf(1, ShadowMediaRecorder.STATE_RELEASED, emptyList<String>()),
            listOf(endedCount, shadowOf(recorders.single()).state, takes.list().orEmpty().toList()),
        )
    }

    @Test
    fun `tells nothing when a take already stopped fails`() = runTest {
        var endedCount: Int = 0
        val phone: MediaPhoneRecorder = phoneRecorder()
        phone.record(homeFrame, longest = 15.seconds, onEnded = { endedCount += 1 })
        val stopped: MediaRecorder = recorders.single()
        val listener: MediaRecorder.OnErrorListener? = shadowOf(stopped).errorListener
        phone.stop()

        listener?.onError(stopped, MediaRecorder.MEDIA_RECORDER_ERROR_UNKNOWN, 0)

        assertEquals(0, endedCount)
    }

    @Test
    fun `a take that fails while it stops leaves the next take recording`() = runTest {
        val phone: MediaPhoneRecorder = phoneRecorder()
        phone.record(homeFrame, longest = 15.seconds, onEnded = {})
        ask { phone.stop() }
        ask { phone.record(waterFrame, longest = 15.seconds, onEnded = {}) }

        failRecording(recorders.single())
        runCurrent()

        assertEquals(ShadowMediaRecorder.STATE_RECORDING, shadowOf(recorders.last()).state)
    }
}

private fun reachLongest(recorder: MediaRecorder) {
    shadowOf(recorder).infoListener?.onInfo(recorder, MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED, 0)
}

private fun failRecording(recorder: MediaRecorder) {
    shadowOf(recorder).errorListener?.onError(recorder, MediaRecorder.MEDIA_RECORDER_ERROR_UNKNOWN, 0)
}

private val homeFrame: TakeName = TakeName.OfFrame("This is my home.")

private val waterFrame: TakeName = TakeName.OfFrame("I drink water.")
