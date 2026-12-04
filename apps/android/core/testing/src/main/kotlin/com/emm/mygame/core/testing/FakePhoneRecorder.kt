package com.emm.mygame.core.testing

import com.emm.mygame.core.model.voice.PhoneRecorder

class FakePhoneRecorder(isAllowed: Boolean) : PhoneRecorder {

    private var allowed: Boolean = isAllowed

    private var takeCount: Int = 0

    private var recordingTake: Int? = null

    private var heldTake: Int? = null

    private val _played: MutableList<Int> = mutableListOf()

    override val isAllowed: Boolean
        get() = allowed

    val isRecording: Boolean
        get() = recordingTake != null

    val played: List<Int>
        get() = _played.toList()

    fun allow(isAllowed: Boolean) {
        allowed = isAllowed
    }

    override fun record(): Boolean {
        if (!allowed) return false
        takeCount += 1
        recordingTake = takeCount
        heldTake = null
        return true
    }

    override fun stop(): Boolean {
        val take: Int = recordingTake ?: return heldTake != null
        recordingTake = null
        heldTake = take
        return true
    }

    override fun play() {
        heldTake?.let(_played::add)
    }
}
