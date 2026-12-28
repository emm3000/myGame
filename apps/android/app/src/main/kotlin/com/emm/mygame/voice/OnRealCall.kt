package com.emm.mygame.voice

import android.content.Context
import android.media.AudioManager
import android.os.Build

internal fun Context.onRealCall(answered: () -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    getSystemService(AudioManager::class.java).addOnModeChangedListener(mainExecutor) { mode: Int ->
        if (mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION) answered()
    }
}
