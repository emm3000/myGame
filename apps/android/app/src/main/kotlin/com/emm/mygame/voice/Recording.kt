package com.emm.mygame.voice

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.emm.mygame.core.model.voice.TakeName

internal class Recording(
    val recorder: MediaRecorder,
    val take: TakeName,
    private val silence: SilenceWatch?,
) {

    val wasSilenced: Boolean
        get() = silence?.wasSilenced == true

    suspend fun startsSilenced(): Boolean = silence?.startsSilenced() == true

    fun release() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            silence?.let(recorder::unregisterAudioRecordingCallback)
        }
        recorder.release()
    }
}

internal fun MediaRecorder.watchSilenceOf(take: TakeName, context: Context, onSilenced: () -> Unit): SilenceWatch? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || take !is TakeName.OfTalk) return null
    val watch = SilenceWatch(onSilenced)
    registerAudioRecordingCallback(context.mainExecutor, watch)
    return watch
}
