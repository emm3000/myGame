package com.emm.mygame.voice

import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.Build
import androidx.annotation.RequiresApi
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

internal class SilenceWatch(private val onSilenced: () -> Unit) : AudioManager.AudioRecordingCallback() {

    private val firstReport: CompletableDeferred<Boolean> = CompletableDeferred()

    @Volatile
    var wasSilenced: Boolean = false
        private set

    @RequiresApi(Build.VERSION_CODES.Q)
    override fun onRecordingConfigChanged(configs: List<AudioRecordingConfiguration>) {
        val isSilenced: Boolean = configs.any(AudioRecordingConfiguration::isClientSilenced)
        if (isSilenced) wasSilenced = true
        val isFirstReport: Boolean = firstReport.complete(isSilenced)
        if (isSilenced && !isFirstReport) onSilenced()
    }

    suspend fun startsSilenced(): Boolean {
        withTimeoutOrNull(longestFirstReport) { firstReport.await() }
        firstReport.complete(false)
        return firstReport.await()
    }
}

private val longestFirstReport: Duration = 500.milliseconds
