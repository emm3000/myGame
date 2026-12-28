package com.emm.mygame.voice

import android.content.Context
import android.media.AudioManager
import com.emm.mygame.core.model.voice.RealCall

internal class AudioModeRealCall(private val context: Context) : RealCall {

    override val isGoingOn: Boolean
        get() = isRealCall(context.getSystemService(AudioManager::class.java).mode)
}

internal fun isRealCall(audioMode: Int): Boolean =
    audioMode == AudioManager.MODE_IN_CALL || audioMode == AudioManager.MODE_IN_COMMUNICATION
