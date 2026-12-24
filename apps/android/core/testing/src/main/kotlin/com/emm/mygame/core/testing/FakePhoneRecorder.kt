package com.emm.mygame.core.testing

import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.TakeEnd
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.model.voice.TakeStart
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakePhoneRecorder(isAllowed: Boolean) : PhoneRecorder {

    internal val queue: PausableQueue = PausableQueue()

    private var microphone: Microphone = Microphone.Hearing

    private var recording: Recording? = null

    private var heard: Duration = 12.seconds

    internal val takes: MutableMap<TakeName, Int> = mutableMapOf()

    private var playRequests: Int = 0

    private val _played: MutableList<Int> = mutableListOf()

    private val _longests: MutableList<Duration> = mutableListOf()

    private val _isSounding: MutableStateFlow<Boolean> = MutableStateFlow(false)

    override var isAllowed: Boolean = isAllowed
        private set

    override val isSounding: StateFlow<Boolean> = _isSounding.asStateFlow()

    var takeCount: Int = 0
        private set

    var bytesLeft: Long = Long.MAX_VALUE

    var endsWhileStarting: Boolean = false

    val isRecording: Boolean
        get() = recording != null

    var isPlaying: Boolean = false
        private set

    val heldFrames: Set<String>
        get() = takes.keys.filterIsInstance<TakeName.OfFrame>().map(TakeName.OfFrame::frame).toSet()

    val heldTalkTakes: Set<TakeName.OfTalk>
        get() = takes.keys.filterIsInstance<TakeName.OfTalk>().toSet()

    val heldKeptTakes: Set<TakeName.OfKeptTalk>
        get() = takes.keys.filterIsInstance<TakeName.OfKeptTalk>().toSet()

    val played: List<Int>
        get() = _played.toList()

    val longests: List<Duration>
        get() = _longests.toList()

    fun allow(isAllowed: Boolean) {
        this.isAllowed = isAllowed
    }

    fun hold(microphone: Microphone) {
        this.microphone = microphone
        val silenced: Recording = recording?.takeIf { microphone == Microphone.Silenced } ?: return
        recording = silenced.copy(isSilenced = true)
        silenced.onEnded()
    }

    fun holdTake(frame: String) {
        holdTake(TakeName.OfFrame(frame))
    }

    fun holdTake(take: TakeName) {
        takeCount += 1
        takes[take] = takeCount
    }

    fun hear(length: Duration) {
        heard = length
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

    override suspend fun freeBytes(): Long = queue.answerOf { bytesLeft }

    override suspend fun holdsTake(take: TakeName): Boolean = queue.answerOf { take in takes }

    override suspend fun record(take: TakeName, longest: Duration, onEnded: () -> Unit): TakeStart = queue.answerOf {
        finishPlaying()
        _longests += longest
        if (microphone == Microphone.Busy || microphone == Microphone.Silenced) {
            return@answerOf TakeStart.MicrophoneBusy
        }
        if (microphone == Microphone.Unwritable) return@answerOf TakeStart.Failed
        takeCount += 1
        recording = Recording(take, takeCount, onEnded)
        if (endsWhileStarting) {
            pauseQueue()
            hold(Microphone.Silenced)
            hold(Microphone.Hearing)
        }
        TakeStart.Started
    }

    override suspend fun stop(): TakeEnd = queue.answerOf {
        val stopped: Recording = recording ?: return@answerOf TakeEnd.Cut
        recording = null
        if (stopped.isSilenced || microphone == Microphone.Silent) return@answerOf TakeEnd.Cut
        takes[stopped.name] = stopped.take
        TakeEnd.Kept(heard)
    }

    override suspend fun dropTake() {
        queue.answerOf { recording = null }
    }

    fun finishPlaying() {
        isPlaying = false
        _isSounding.value = false
    }

    override fun play(take: TakeName): PhoneSound {
        playRequests += 1
        val request: Int = playRequests
        _isSounding.value = false
        queue.run {
            val held: Int = takes[take] ?: return@run
            _played += held
            isPlaying = true
            _isSounding.value = true
        }
        return PhoneSound { if (request == playRequests) stopPlaying() }
    }

    override fun stopPlaying() {
        _isSounding.value = false
        queue.run(::finishPlaying)
    }

    internal fun dropTalkTake() {
        if (recording?.name is TakeName.OfTalk) recording = null
    }

    override fun deleteTakes() {
        queue.run {
            finishPlaying()
            recording = null
            takes.clear()
        }
    }

    enum class Microphone { Hearing, Busy, Silent, Silenced, Unwritable }

    private data class Recording(
        val name: TakeName,
        val take: Int,
        val onEnded: () -> Unit,
        val isSilenced: Boolean = false,
    )
}

internal class PausableQueue {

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
