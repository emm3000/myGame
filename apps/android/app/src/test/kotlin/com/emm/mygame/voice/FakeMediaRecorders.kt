package com.emm.mygame.voice

import android.content.Context
import android.media.MediaRecorder
import java.io.File
import java.io.IOException
import org.robolectric.Shadows.shadowOf

internal open class HearingRecorder(context: Context) : MediaRecorder(context) {

    override fun start() {
        super.start()
        File(shadowOf(this).outputPath).writeText("heard")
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
