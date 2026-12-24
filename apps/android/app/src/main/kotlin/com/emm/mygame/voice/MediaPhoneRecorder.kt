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
import java.security.MessageDigest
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

    private val takes: File by lazy { File(context.noBackupFilesDir, TAKES_DIRECTORY_NAME) }

    private val unfinishedTake: File by lazy { File(takes, UNFINISHED_TAKE_NAME) }

    @Volatile
    private var recording: Recording? = null

    private var playing: Playing? = null

    private val mark = PlayingMark()

    override val isAllowed: Boolean
        get() = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    override val isSounding: StateFlow<Boolean> = mark.isSounding

    override suspend fun holdsTake(take: TakeName): Boolean = answerOf { fileOf(take).exists() }

    override suspend fun record(take: TakeName, longest: Duration, onEnded: () -> Unit): Boolean =
        answerOf { hasStartedTake(take, longest, onEnded) }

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
            takes.forEach { take: TakeName -> fileOf(take).delete() }
        }
    }

    override fun deleteTakes() {
        queue.launch {
            dropPlaying()
            dropRecording()
            takes.listFiles().orEmpty().forEach(File::delete)
        }
    }

    private suspend fun <T> answerOf(work: () -> T): T = queue.async { work() }.await()

    private fun hasStartedTake(take: TakeName, longest: Duration, onEnded: () -> Unit): Boolean {
        dropPlaying()
        takes.mkdirs()
        val started: MediaRecorder = newRecorder()
        val tellEnded: (MediaRecorder) -> Unit = { ended: MediaRecorder -> if (isRecordingWith(ended)) onEnded() }
        val dropFailed: (MediaRecorder) -> Unit = { failed: MediaRecorder -> dropFailedTake(failed, onEnded) }
        recording = Recording(started, take)
        if (started.hasStartedInto(unfinishedTake, longest, tellEnded, dropFailed)) return true
        dropRecording()
        return false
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
        val isTakeHeard: Boolean = stopped.recorder.hasHeardTake()
        stopped.recorder.release()
        if (!isTakeHeard) return TakeEnd.Cut
        val length: Duration = lengthOf(unfinishedTake) ?: return TakeEnd.Cut.also { unfinishedTake.delete() }
        return if (unfinishedTake.renameTo(fileOf(stopped.take))) TakeEnd.Kept(length) else TakeEnd.Cut
    }

    private fun dropUnfinishedTake() {
        dropRecording()
        unfinishedTake.delete()
    }

    private fun dropRecording() {
        recording?.recorder?.release()
        recording = null
    }

    private fun startPlaying(take: TakeName, request: Int) {
        dropPlaying()
        val player: MediaPlayer = newPlayer()
        val releaseEnded: (MediaPlayer) -> Unit = { ended: MediaPlayer -> queue.launch { release(ended) } }
        if (!player.hasStartedFrom(fileOf(take), onEnd = releaseEnded)) return player.release()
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

    private fun fileOf(take: TakeName): File = File(takes, "${fileNameOf(take)}.m4a")

    private class Recording(val recorder: MediaRecorder, val take: TakeName)

    private class Playing(val player: MediaPlayer, val request: Int, val take: TakeName)
}

private fun fileNameOf(take: TakeName): String = when (take) {
    is TakeName.OfFrame -> sha256Of(take.frame)
    is TakeName.OfTalk -> "talk-${take.task.name}-${take.place.name}"
}

private fun sha256Of(frame: String): String =
    MessageDigest.getInstance("SHA-256").digest(frame.encodeToByteArray()).toHexString()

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

private const val TAKES_DIRECTORY_NAME: String = "takes"

private const val UNFINISHED_TAKE_NAME: String = "unfinished.m4a"

private const val SAMPLES_PER_SECOND: Int = 44_100

private const val BITS_PER_SECOND: Int = 64_000
