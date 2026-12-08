package com.emm.mygame.core.ui.voice

import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope

class FrameVoice(
    voice: PhoneVoice,
    private val recorder: PhoneRecorder,
    scope: CoroutineScope,
    clock: Clock,
    private val onAskToRecord: () -> Unit,
    private val onChange: () -> Unit,
) {

    private val sounds = FrameSounds(voice, recorder, scope)

    private val takes = FrameTakes(recorder, scope, clock, ::draw)

    private var drawn: Recorder = Recorder.Ready

    private var isScreenShown: Boolean = true

    var frame: SpokenFrame? = null
        private set

    val state: VoiceControlsState
        get() = VoiceControlsState(
            canListen = sounds.canListen,
            recorder = drawn,
            hasTake = frame?.let { held: SpokenFrame -> takes.holds(held.text) } == true,
            sounding = sounds.sounding,
        )

    fun followSounds() {
        sounds.follow(onChange)
    }

    fun show() {
        if (isScreenShown) return
        isScreenShown = true
        if (drawn == Recorder.Denied && recorder.isAllowed) draw(Recorder.Ready)
        if (drawn == Recorder.Asking && recorder.isAllowed) answerAsk(isGranted = true)
        findTake()
    }

    fun hide() {
        stop()
        isScreenShown = false
    }

    fun leave() {
        if (drawn == Recorder.Asking) draw(Recorder.Ready)
    }

    fun moveTo(next: SpokenFrame?) {
        stop()
        if (drawn != Recorder.Denied) drawn = Recorder.Ready
        hold(next)
    }

    fun followRead(next: SpokenFrame?) {
        if (next == frame) return
        if (frame != null) stop()
        if (drawn is Recorder.Recording) drawn = Recorder.Ready
        hold(next)
    }

    fun listen() {
        val spoken: SpokenFrame = frame ?: return
        if (isScreenShown && sounds.canListen) sounds.tapListen(spoken, closeMicrophone = takes::closeMicrophone)
    }

    fun record() {
        if (!isScreenShown || drawn != Recorder.Ready) return
        val recorded: SpokenFrame = frame ?: return
        sounds.silence()
        if (recorder.isAllowed) return takes.record(recorded.text)
        draw(Recorder.Asking)
        onAskToRecord()
    }

    fun answerAsk(isGranted: Boolean) {
        if (drawn != Recorder.Asking) return
        if (!isGranted) return draw(Recorder.Denied)
        if (!isScreenShown) return
        val recorded: SpokenFrame = frame ?: return draw(Recorder.Ready)
        sounds.silence()
        takes.record(recorded.text)
    }

    fun playTake() {
        val played: SpokenFrame = frame ?: return
        if (!isScreenShown || takes.isStarting || drawn is Recorder.Recording) return
        if (takes.holds(played.text)) sounds.tapPlayTake(played)
    }

    fun stop() {
        if (!isScreenShown) return
        sounds.silence()
        takes.stop()
    }

    private fun hold(next: SpokenFrame?) {
        frame = next
        findTake()
    }

    private fun findTake() {
        frame?.let { held: SpokenFrame -> takes.find(held.text, onTakeFound = onChange) }
    }

    private fun draw(recorder: Recorder) {
        drawn = recorder
        onChange()
    }
}
