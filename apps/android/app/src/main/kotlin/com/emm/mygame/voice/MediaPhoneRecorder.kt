package com.emm.mygame.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.emm.mygame.core.model.voice.PhoneRecorder
import java.io.File
import java.io.IOException
import java.security.MessageDigest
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

    override suspend fun holdsTake(frame: String): Boolean = answerOf { takeOf(frame).exists() }

    override suspend fun record(frame: String, onLongestReached: () -> Unit): Boolean =
        answerOf { hasStartedTake(frame, onLongestReached) }

    override suspend fun stop(): Boolean = answerOf(::hasKeptTake)

    override fun dropTake() {
        queue.launch {
            dropRecording()
            unfinishedTake.delete()
        }
    }

    override fun play(frame: String) {
        val request: Int = mark.newRequest()
        queue.launch { startPlaying(frame, request) }
    }

    override fun stopPlaying() {
        mark.newRequest()
        queue.launch { dropPlaying() }
    }

    override fun deleteTakes() {
        queue.launch {
            dropPlaying()
            dropRecording()
            takes.listFiles().orEmpty().forEach(File::delete)
        }
    }

    private suspend fun answerOf(work: () -> Boolean): Boolean = queue.async { work() }.await()

    private fun hasStartedTake(frame: String, onLongestReached: () -> Unit): Boolean {
        dropPlaying()
        takes.mkdirs()
        val started: MediaRecorder = newRecorder()
        val tellLongest: (MediaRecorder) -> Unit = { ended: MediaRecorder ->
            if (recording?.recorder === ended) onLongestReached()
        }
        if (!started.hasStartedInto(unfinishedTake, tellLongest)) {
            started.release()
            return false
        }
        recording = Recording(started, takeOf(frame))
        return true
    }

    private fun hasKeptTake(): Boolean {
        val stopped: Recording = recording ?: return false
        recording = null
        val isTakeHeard: Boolean = stopped.recorder.hasHeardTake()
        stopped.recorder.release()
        return isTakeHeard && unfinishedTake.renameTo(stopped.take)
    }

    private fun dropRecording() {
        recording?.recorder?.release()
        recording = null
    }

    private fun startPlaying(frame: String, request: Int) {
        dropPlaying()
        val player: MediaPlayer = newPlayer()
        val releaseEnded: (MediaPlayer) -> Unit = { ended: MediaPlayer -> queue.launch { release(ended) } }
        if (!player.hasStartedFrom(takeOf(frame), onEnd = releaseEnded)) return player.release()
        playing = Playing(player, request)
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

    private fun takeOf(frame: String): File = File(takes, "${sha256Of(frame)}.m4a")

    private class Recording(val recorder: MediaRecorder, val take: File)

    private class Playing(val player: MediaPlayer, val request: Int)
}

private fun sha256Of(frame: String): String =
    MessageDigest.getInstance("SHA-256").digest(frame.encodeToByteArray()).toHexString()

// MediaRecorder.setAudioSource() and start() throw a bare RuntimeException when another app holds the microphone
@Suppress("TooGenericExceptionCaught")
private fun MediaRecorder.hasStartedInto(take: File, onLongestReached: (MediaRecorder) -> Unit): Boolean = try {
    setAudioSource(MediaRecorder.AudioSource.MIC)
    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
    setAudioSamplingRate(SAMPLES_PER_SECOND)
    setAudioEncodingBitRate(BITS_PER_SECOND)
    setMaxDuration(LONGEST_TAKE_MILLIS)
    setOnInfoListener { told: MediaRecorder, what: Int, _: Int ->
        if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) onLongestReached(told)
    }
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

private const val LONGEST_TAKE_MILLIS: Int = 15_000
