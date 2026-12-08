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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

internal class MediaPhoneRecorder(
    private val context: Context,
    private val newRecorder: () -> MediaRecorder,
    private val newPlayer: () -> MediaPlayer,
    private val disk: CoroutineScope,
) : PhoneRecorder {

    private val takes: File by lazy { File(context.noBackupFilesDir, TAKES_DIRECTORY_NAME) }

    private val unfinishedTake: File by lazy { File(takes, UNFINISHED_TAKE_NAME) }

    private var recording: Recording? = null

    private var playing: MediaPlayer? = null

    override val isAllowed: Boolean
        get() = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    override suspend fun holdsTake(frame: String): Boolean = disk.async { takeOf(frame).exists() }.await()

    override fun record(frame: String, onLongestReached: () -> Unit): Boolean {
        stopPlaying()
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

    override fun stop(): Boolean {
        val stopped: Recording = recording ?: return false
        recording = null
        val isTakeHeard: Boolean = stopped.recorder.hasHeardTake()
        stopped.recorder.release()
        return isTakeHeard && unfinishedTake.renameTo(stopped.take)
    }

    override fun play(frame: String) {
        stopPlaying()
        val player: MediaPlayer = newPlayer()
        if (!player.hasStartedFrom(takeOf(frame), onEnd = ::release)) return player.release()
        playing = player
    }

    override fun stopPlaying() {
        playing?.release()
        playing = null
    }

    override fun deleteTakes() {
        stopPlaying()
        dropRecording()
        disk.launch { takes.listFiles().orEmpty().forEach(File::delete) }
    }

    private fun dropRecording() {
        recording?.recorder?.release()
        recording = null
    }

    private fun release(ended: MediaPlayer) {
        ended.release()
        if (playing === ended) playing = null
    }

    private fun takeOf(frame: String): File = File(takes, "${sha256Of(frame)}.m4a")

    private class Recording(val recorder: MediaRecorder, val take: File)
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
