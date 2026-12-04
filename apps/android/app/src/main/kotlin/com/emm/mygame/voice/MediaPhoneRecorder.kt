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

internal class MediaPhoneRecorder(
    private val context: Context,
    private val newRecorder: () -> MediaRecorder,
    private val newPlayer: () -> MediaPlayer,
) : PhoneRecorder {

    private val take: File = File(context.cacheDir, TAKE_FILE_NAME)

    private var recording: MediaRecorder? = null

    private var playing: MediaPlayer? = null

    override val isAllowed: Boolean
        get() = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    override fun record(): Boolean {
        stopPlaying()
        val started: MediaRecorder = newRecorder()
        if (!started.hasStartedInto(take)) {
            started.release()
            return false
        }
        recording = started
        return true
    }

    override fun stop(): Boolean {
        val stopped: MediaRecorder = recording ?: return false
        recording = null
        val isTakeKept: Boolean = stopped.hasKeptTake()
        stopped.release()
        return isTakeKept
    }

    override fun play() {
        stopPlaying()
        val player: MediaPlayer = newPlayer()
        if (!player.hasStartedFrom(take, onEnd = ::release)) return player.release()
        playing = player
    }

    private fun stopPlaying() {
        playing?.release()
        playing = null
    }

    private fun release(ended: MediaPlayer) {
        ended.release()
        if (playing === ended) playing = null
    }
}

// MediaRecorder.setAudioSource() and start() throw a bare RuntimeException when another app holds the microphone
@Suppress("TooGenericExceptionCaught")
private fun MediaRecorder.hasStartedInto(take: File): Boolean = try {
    setAudioSource(MediaRecorder.AudioSource.MIC)
    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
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
private fun MediaRecorder.hasKeptTake(): Boolean = try {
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

private const val TAKE_FILE_NAME: String = "take.m4a"
