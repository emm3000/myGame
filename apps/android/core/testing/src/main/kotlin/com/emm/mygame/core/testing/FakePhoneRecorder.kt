package com.emm.mygame.core.testing

import com.emm.mygame.core.model.voice.PhoneRecorder
import kotlinx.coroutines.CompletableDeferred

class FakePhoneRecorder(isAllowed: Boolean) : PhoneRecorder {

    private val queue: PausableQueue = PausableQueue()

    private var allowed: Boolean = isAllowed

    private var microphone: Microphone = Microphone.Hearing

    private var recording: Recording? = null

    private val takes: MutableMap<String, Int> = mutableMapOf()

    private val _played: MutableList<Int> = mutableListOf()

    override val isAllowed: Boolean
        get() = allowed

    var takeCount: Int = 0
        private set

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

    fun holdTake(frame: String) {
        takeCount += 1
        takes[frame] = takeCount
    }

    fun reachLongest() {
        recording?.onLongestReached?.invoke()
    }

    fun pauseQueue() {
        queue.pause()
    }

    fun resumeQueue() {
        queue.resume()
    }

    override suspend fun holdsTake(frame: String): Boolean = queue.answerOf { frame in takes }

    override suspend fun record(frame: String, onLongestReached: () -> Unit): Boolean = queue.answerOf {
        isPlaying = false
        if (microphone == Microphone.Busy) return@answerOf false
        takeCount += 1
        recording = Recording(frame, takeCount, onLongestReached)
        true
    }

    override suspend fun stop(): Boolean = queue.answerOf {
        val stopped: Recording = recording ?: return@answerOf false
        recording = null
        if (microphone == Microphone.Silent) return@answerOf false
        takes[stopped.frame] = stopped.take
        true
    }

    override fun dropTake() {
        queue.run { recording = null }
    }

    override fun play(frame: String) {
        queue.run {
            val take: Int = takes[frame] ?: return@run
            _played += take
            isPlaying = true
        }
    }

    override fun stopPlaying() {
        queue.run { isPlaying = false }
    }

    override fun deleteTakes() {
        queue.run {
            isPlaying = false
            recording = null
            takes.clear()
        }
    }

    enum class Microphone { Hearing, Busy, Silent }

    private data class Recording(val frame: String, val take: Int, val onLongestReached: () -> Unit)
}

private class PausableQueue {

    private val waiting: ArrayDeque<() -> Unit> = ArrayDeque()

    private var isPaused: Boolean = false

    fun pause() {
        isPaused = true
    }

    fun resume() {
        isPaused = false
        while (waiting.isNotEmpty()) waiting.removeFirst().invoke()
    }

    fun run(work: () -> Unit) {
        if (isPaused) waiting += work else work()
    }

    suspend fun <T> answerOf(work: () -> T): T {
        val answer: CompletableDeferred<T> = CompletableDeferred()
        run { answer.complete(work()) }
        return answer.await()
    }
}
