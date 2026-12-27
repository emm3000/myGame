package com.emm.mygame.voice

import android.content.Context
import android.media.MediaRecorder
import com.emm.mygame.core.model.voice.TakeEnd
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.model.voice.TakeStart
import java.io.File
import java.io.IOException
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class TakeRecorder(
    private val context: Context,
    private val hold: MicrophoneHold,
    private val queue: CoroutineScope,
    private val newRecorder: () -> MediaRecorder,
    private val files: TakeFiles,
    private val lengthOf: (File) -> Duration?,
) {

    @Volatile
    private var recording: Recording? = null

    val current: Recording?
        get() = recording

    fun start(take: TakeName, longest: Duration, onEnded: () -> Unit): TakeStart {
        if (!hold.claim(this)) return TakeStart.MicrophoneBusy
        files.prepare()
        val recorder: MediaRecorder = newRecorder()
        val tellEnded: (MediaRecorder) -> Unit = { ended: MediaRecorder -> if (isRecordingWith(ended)) onEnded() }
        val dropFailed: (MediaRecorder) -> Unit = { failed: MediaRecorder -> dropFailedTake(failed, onEnded) }
        val silence: SilenceWatch? = recorder.watchSilenceOf(take, context) { tellEnded(recorder) }
        recording = Recording(recorder, take, silence)
        val start: TakeStart = recorder.startInto(files.unfinished, longest, tellEnded, dropFailed)
        if (start != TakeStart.Started) dropUnfinishedTake()
        return start
    }

    fun end(): TakeEnd {
        val stopped: Recording = recording ?: return TakeEnd.Cut
        recording = null
        val isTakeHeard: Boolean = stopped.recorder.hasHeardTake() && !stopped.wasSilenced
        stopped.release()
        hold.release(this)
        val length: Duration? = if (isTakeHeard) lengthOf(files.unfinished) else null
        if (length != null && files.nameUnfinished(stopped.take)) return TakeEnd.Kept(length)
        files.unfinished.delete()
        return TakeEnd.Cut
    }

    fun dropUnfinishedTake() {
        dropRecording()
        files.unfinished.delete()
    }

    fun dropRecording() {
        recording?.release()
        recording = null
        hold.release(this)
    }

    private fun dropFailedTake(failed: MediaRecorder, onEnded: () -> Unit) {
        if (!isRecordingWith(failed)) return
        queue.launch { if (isRecordingWith(failed)) dropUnfinishedTake() }
        onEnded()
    }

    private fun isRecordingWith(recorder: MediaRecorder): Boolean = recording?.recorder === recorder
}

// MediaRecorder.setAudioSource() and start() throw a bare RuntimeException when another app holds the microphone
@Suppress("TooGenericExceptionCaught")
private fun MediaRecorder.startInto(
    take: File,
    longest: Duration,
    onLongestReached: (MediaRecorder) -> Unit,
    onError: (MediaRecorder) -> Unit,
): TakeStart = try {
    setAudioSource(MediaRecorder.AudioSource.MIC)
    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
    setAudioSamplingRate(SAMPLES_PER_SECOND)
    setAudioEncodingBitRate(BITS_PER_SECOND)
    setMaxDuration(longest.inWholeMilliseconds.toInt())
    setOnInfoListener { told: MediaRecorder, what: Int, _: Int ->
        if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) onLongestReached(told)
    }
    setOnErrorListener { failed: MediaRecorder, _: Int, _: Int -> onError(failed) }
    setOutputFile(take.path)
    prepare()
    start()
    TakeStart.Started
} catch (_: IOException) {
    TakeStart.Failed
} catch (_: RuntimeException) {
    TakeStart.MicrophoneBusy
}

// MediaRecorder.stop() throws a bare RuntimeException when no audio arrived before it
@Suppress("TooGenericExceptionCaught")
private fun MediaRecorder.hasHeardTake(): Boolean = try {
    stop()
    true
} catch (_: RuntimeException) {
    false
}

private const val SAMPLES_PER_SECOND: Int = 44_100

private const val BITS_PER_SECOND: Int = 64_000
