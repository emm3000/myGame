package com.emm.mygame.voice

import java.util.concurrent.atomic.AtomicReference

internal class MicrophoneHold {

    private val holder: AtomicReference<Any?> = AtomicReference(null)

    fun claim(claimant: Any): Boolean = holder.compareAndSet(null, claimant) || holder.get() === claimant

    fun release(claimant: Any) {
        holder.compareAndSet(claimant, null)
    }
}
