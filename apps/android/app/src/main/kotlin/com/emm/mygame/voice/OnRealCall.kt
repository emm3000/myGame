package com.emm.mygame.voice

import android.content.Context
import android.media.AudioManager
import android.os.Build

internal fun Context.onRealCall(answered: () -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    getSystemService(AudioManager::class.java).addOnModeChangedListener(mainExecutor) { mode: Int ->
        if (isRealCall(mode)) answered()
    }
}
