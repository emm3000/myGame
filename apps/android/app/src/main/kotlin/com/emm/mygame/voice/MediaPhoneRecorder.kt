package com.emm.mygame.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.TakeEnd
import com.emm.mygame.core.model.voice.TakeName
import java.io.File
import java.io.IOException
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class MediaPhoneRecorder(
    private val context: Context,
    private val newRecorder: () -> MediaRecorder,
    private val newPlayer: () -> MediaPlayer,
    dispatcher: CoroutineDispatcher,
    private val lengthOf: (File) -> Duration?,
) : PhoneRecorder {

    private val queue: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher.limitedParallelism(1))

    private val files: TakeFiles by lazy { TakeFiles(context.noBackupFilesDir) }

    @Volatile
    private var recording: Recording? = null

    private var playing: Playing? = null

    private val mark = PlayingMark()

    override val isAllowed: Boolean
        get() = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    override val isSounding: StateFlow<Boolean> = mark.isSounding

    override suspend fun freeBytes(): Long = answerOf { files.freeBytes }

    override suspend fun holdsTake(take: TakeName): Boolean = answerOf { files.of(take).exists() }

    override suspend fun record(take: TakeName, longest: Duration, onEnded: () -> Unit): Boolean {
        val started: Recording = answerOf { startTake(take, longest, onEnded) } ?: return false
        if (!started.startsSilenced()) return true
        answerOf { if (recording === started) dropUnfinishedTake() }
        return false
    }

    override suspend fun stop(): TakeEnd = answerOf(::endTake)

    override suspend fun dropTake() {
        answerOf(::dropUnfinishedTake)
    }

    override fun play(take: TakeName): PhoneSound {
        val request: Int = mark.newRequest()
        queue.launch { startPlaying(take, request) }
        return PhoneSound { if (mark.isLatest(request)) stopPlaying() }
    }

    override fun stopPlaying() {
        mark.newRequest()
        queue.launch { dropPlaying() }
    }

    override fun delete(takes: Set<TakeName>) {
        queue.launch {
            if (playing?.take in takes) dropPlaying()
            if (recording == null || recording?.take in takes) dropUnfinishedTake()
            takes.forEach { take: TakeName -> files.of(take).delete() }
        }
    }

    override fun deleteTakes() {
        queue.launch {
            dropPlaying()
            dropRecording()
            files.deleteAll()
        }
    }

    private suspend fun <T> answerOf(work: () -> T): T = queue.async { work() }.await()

    private fun startTake(take: TakeName, longest: Duration, onEnded: () -> Unit): Recording? {
        dropPlaying()
        files.prepare()
        val recorder: MediaRecorder = newRecorder()
        val tellEnded: (MediaRecorder) -> Unit = { ended: MediaRecorder -> if (isRecordingWith(ended)) onEnded() }
        val dropFailed: (MediaRecorder) -> Unit = { failed: MediaRecorder -> dropFailedTake(failed, onEnded) }
        val silence: SilenceWatch? = recorder.watchSilenceOf(take, context) { tellEnded(recorder) }
        val started = Recording(recorder, take, silence)
        recording = started
        if (recorder.hasStartedInto(files.unfinished, longest, tellEnded, dropFailed)) return started
        dropUnfinishedTake()
        return null
    }

    private fun dropFailedTake(failed: MediaRecorder, onEnded: () -> Unit) {
        if (!isRecordingWith(failed)) return
        queue.launch { if (isRecordingWith(failed)) dropUnfinishedTake() }
        onEnded()
    }

    private fun isRecordingWith(recorder: MediaRecorder): Boolean = recording?.recorder === recorder

    private fun endTake(): TakeEnd {
        val stopped: Recording = recording ?: return TakeEnd.Cut
        recording = null
        val isTakeHeard: Boolean = stopped.recorder.hasHeardTake() && !stopped.wasSilenced
        stopped.release()
        val length: Duration? = if (isTakeHeard) lengthOf(files.unfinished) else null
        if (length != null && files.unfinished.renameTo(files.of(stopped.take))) return TakeEnd.Kept(length)
        files.unfinished.delete()
        return TakeEnd.Cut
    }

    private fun dropUnfinishedTake() {
        dropRecording()
        files.unfinished.delete()
    }

    private fun dropRecording() {
        recording?.release()
        recording = null
    }

    private fun startPlaying(take: TakeName, request: Int) {
        dropPlaying()
        val player: MediaPlayer = newPlayer()
        val releaseEnded: (MediaPlayer) -> Unit = { ended: MediaPlayer -> queue.launch { release(ended) } }
        if (!player.hasStartedFrom(files.of(take), onEnd = releaseEnded)) return player.release()
        playing = Playing(player, request, take)
        mark.started(request)
    }

    private fun dropPlaying() {
        val dropped: Playing = playing ?: return
        playing = null
        dropped.player.release()
        mark.ended(dropped.request)
    }

    private fun release(ended: MediaPlayer) {
        if (playing?.player === ended) return dropPlaying()
        ended.release()
    }

    private class Playing(val player: MediaPlayer, val request: Int, val take: TakeName)
}

// MediaRecorder.setAudioSource() and start() throw a bare RuntimeException when another app holds the microphone
@Suppress("TooGenericExceptionCaught")
private fun MediaRecorder.hasStartedInto(
    take: File,
    longest: Duration,
    onLongestReached: (MediaRecorder) -> Unit,
    onError: (MediaRecorder) -> Unit,
): Boolean = try {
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
    true
} catch (_: IOException) {
    false
} catch (_: RuntimeException) {
    false
}

// MediaRecorder.stop() throws a bare RuntimeException when no audio arrived before it
@Suppress("TooGenericExceptionCaught")
private fun MediaRecorder.hasHeardTake(): Boolean = try {
    stop()
    true
} catch (_: RuntimeException) {
    false
}

private fun MediaPlayer.hasStartedFrom(take: File, onEnd: (MediaPlayer) -> Unit): Boolean = try {
    setDataSource(take.path)
    setOnCompletionListener(onEnd)
    setOnErrorListener { failed: MediaPlayer, _: Int, _: Int ->
        onEnd(failed)
        true
    }
    prepare()
    start()
    true
} catch (_: IOException) {
    false
} catch (_: IllegalStateException) {
    false
}

private const val SAMPLES_PER_SECOND: Int = 44_100

private const val BITS_PER_SECOND: Int = 64_000
