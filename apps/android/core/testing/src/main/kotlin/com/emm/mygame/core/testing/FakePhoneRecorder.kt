package com.emm.mygame.core.testing

import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneSound
import kotlin.time.Duration
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakePhoneRecorder(isAllowed: Boolean) : PhoneRecorder {

    private val queue: PausableQueue = PausableQueue()

    private var allowed: Boolean = isAllowed

    private var microphone: Microphone = Microphone.Hearing

    private var recording: Recording? = null

    private val takes: MutableMap<String, Int> = mutableMapOf()

    private var playRequests: Int = 0

    private val _played: MutableList<Int> = mutableListOf()

    private val _longests: MutableList<Duration> = mutableListOf()

    private val _isSounding: MutableStateFlow<Boolean> = MutableStateFlow(false)

    override val isAllowed: Boolean
        get() = allowed

    override val isSounding: StateFlow<Boolean> = _isSounding.asStateFlow()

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

    val longests: List<Duration>
        get() = _longests.toList()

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
        recording?.onEnded?.invoke()
    }

    fun fail() {
        val failed: Recording = recording ?: return
        recording = null
        failed.onEnded()
    }

    fun pauseQueue() {
        queue.pause()
    }

    fun resumeQueue() {
        queue.resume()
    }

    override suspend fun holdsTake(frame: String): Boolean = queue.answerOf { frame in takes }

    override suspend fun record(frame: String, longest: Duration, onEnded: () -> Unit): Boolean = queue.answerOf {
        finishPlaying()
        _longests += longest
        if (microphone == Microphone.Busy) return@answerOf false
        takeCount += 1
        recording = Recording(frame, takeCount, onEnded)
        true
    }

    override suspend fun stop(): Boolean = queue.answerOf {
        val stopped: Recording = recording ?: return@answerOf false
        recording = null
        if (microphone == Microphone.Silent) return@answerOf false
        takes[stopped.frame] = stopped.take
        true
    }

    override suspend fun dropTake() {
        queue.answerOf { recording = null }
    }

    fun finishPlaying() {
        isPlaying = false
        _isSounding.value = false
    }

    override fun play(frame: String): PhoneSound {
        playRequests += 1
        val request: Int = playRequests
        _isSounding.value = false
        queue.run {
            val take: Int = takes[frame] ?: return@run
            _played += take
            isPlaying = true
            _isSounding.value = true
        }
        return PhoneSound { if (request == playRequests) stopPlaying() }
    }

    override fun stopPlaying() {
        _isSounding.value = false
        queue.run(::finishPlaying)
    }

    override fun deleteTakes() {
        queue.run {
            finishPlaying()
            recording = null
            takes.clear()
        }
    }

    enum class Microphone { Hearing, Busy, Silent }

    private data class Recording(val frame: String, val take: Int, val onEnded: () -> Unit)
}

private class PausableQueue {

    private val waiting: ArrayDeque<() -> Unit> = ArrayDeque()

    private var isPaused: Boolean = false

    fun pause() {
        isPaused = true
    }

    fun resume() {
        while (waiting.isNotEmpty()) waiting.removeFirst().invoke()
        isPaused = false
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
