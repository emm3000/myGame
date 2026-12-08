package com.emm.mygame.core.testing

import com.emm.mygame.core.model.voice.PhoneRecorder
import kotlinx.coroutines.CompletableDeferred

class FakePhoneRecorder(isAllowed: Boolean) : PhoneRecorder {

    private var allowed: Boolean = isAllowed

    private var microphone: Microphone = Microphone.Hearing

    private var takeCount: Int = 0

    private var recording: Recording? = null

    private var takeReads: CompletableDeferred<Unit> = CompletableDeferred(Unit)

    private val takes: MutableMap<String, Int> = mutableMapOf()

    private val _played: MutableList<Int> = mutableListOf()

    override val isAllowed: Boolean
        get() = allowed

    val isRecording: Boolean
        get() = recording != null

    var isPlaying: Boolean = false
        private set

    val heldFrames: Set<String>
        get() = takes.keys.toSet()

    val played: List<Int>
        get() = _played.toList()

    fun allow(isAllowed: Boolean) {
        allowed = isAllowed
    }

    fun hold(microphone: Microphone) {
        this.microphone = microphone
    }

    fun reachLongest() {
        recording?.onLongestReached?.invoke()
    }

    fun pauseTakeReads() {
        takeReads = CompletableDeferred()
    }

    fun resumeTakeReads() {
        takeReads.complete(Unit)
    }

    override suspend fun holdsTake(frame: String): Boolean {
        takeReads.await()
        return frame in takes
    }

    override fun record(frame: String, onLongestReached: () -> Unit): Boolean {
        stopPlaying()
        if (microphone == Microphone.Busy) return false
        takeCount += 1
        recording = Recording(frame, takeCount, onLongestReached)
        return true
    }

    override fun stop(): Boolean {
        val stopped: Recording = recording ?: return false
        recording = null
        if (microphone == Microphone.Silent) return false
        takes[stopped.frame] = stopped.take
        return true
    }

    override fun play(frame: String) {
        val take: Int = takes[frame] ?: return
        _played += take
        isPlaying = true
    }

    override fun stopPlaying() {
        isPlaying = false
    }

    override fun deleteTakes() {
        stopPlaying()
        recording = null
        takes.clear()
    }

    enum class Microphone { Hearing, Busy, Silent }

    private data class Recording(val frame: String, val take: Int, val onLongestReached: () -> Unit)
}
