package com.emm.mygame.voice

import android.content.Context
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.media.MediaRecorder
import java.io.File
import java.io.IOException
import java.util.concurrent.Executor
import org.robolectric.Shadows.shadowOf
import org.robolectric.util.ReflectionHelpers

internal open class HearingRecorder(context: Context) : MediaRecorder(context) {

    override fun start() {
        super.start()
        File(shadowOf(this).outputPath).writeText("heard")
    }
}

internal class WatchedRecorder(
    private val context: Context,
    private val startsSilenced: Boolean? = null,
) : HearingRecorder(context) {

    private var watch: AudioManager.AudioRecordingCallback? = null

    val isWatched: Boolean
        get() = watch != null

    override fun registerAudioRecordingCallback(executor: Executor, cb: AudioManager.AudioRecordingCallback) {
        watch = cb
    }

    override fun unregisterAudioRecordingCallback(cb: AudioManager.AudioRecordingCallback) {
        check(watch === cb) { "AudioRecordingCallback was not registered" }
        watch = null
    }

    override fun start() {
        super.start()
        startsSilenced?.let(::tellSilenced)
    }

    fun tellSilenced(isSilenced: Boolean) {
        val audio: AudioManager = context.getSystemService(AudioManager::class.java)
        val told: AudioRecordingConfiguration =
            shadowOf(audio).createActiveRecordingConfiguration(0, AudioSource.MIC, context.packageName)
        ReflectionHelpers.setField(told, "mClientSilenced", isSilenced)
        watch?.onRecordingConfigChanged(listOf(told))
    }
}

internal class SlowlyFinishingRecorder(
    context: Context,
    private val whileFinishing: () -> Unit,
) : HearingRecorder(context) {

    override fun stop() {
        val output = File(shadowOf(this).outputPath)
        super.stop()
        whileFinishing()
        output.writeText("heard")
    }
}

internal class UnpreparableRecorder(context: Context) : MediaRecorder(context) {

    override fun prepare() {
        throw IOException("no microphone")
    }
}

internal class BusyMicrophoneRecorder(context: Context) : MediaRecorder(context) {

    // MediaRecorder.start() throws a bare RuntimeException when another app holds the microphone
    @Suppress("TooGenericExceptionThrown")
    override fun start() {
        throw RuntimeException("start failed")
    }
}

internal class SilentRecorder(context: Context) : HearingRecorder(context) {

    // MediaRecorder.stop() throws a bare RuntimeException when no audio arrived before it
    @Suppress("TooGenericExceptionThrown")
    override fun stop() {
        throw RuntimeException("stop failed")
    }
}
