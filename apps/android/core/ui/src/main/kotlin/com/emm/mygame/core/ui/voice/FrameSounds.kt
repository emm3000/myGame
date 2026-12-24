package com.emm.mygame.core.ui.voice

import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.ui.voice.VoiceControlsState.Sounding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class FrameSounds(
    private val voice: PhoneVoice,
    private val recorder: PhoneRecorder,
    private val scope: CoroutineScope,
) {

    private var starting: Job? = null

    private var started: PhoneSound? = null

    val canListen: Boolean
        get() = voice.canSpeak.value

    val sounding: Sounding?
        get() = when {
            voice.isSounding.value -> Sounding.Voice
            recorder.isSounding.value -> Sounding.Take
            else -> null
        }

    fun follow(draw: () -> Unit) {
        listOf(voice.canSpeak, voice.isSounding, recorder.isSounding).forEach { heard: StateFlow<Boolean> ->
            scope.launch { heard.collect { draw() } }
        }
    }

    fun tapListen(frame: SpokenFrame, closeMicrophone: suspend () -> Unit) {
        startOrStop(voice.isSounding.value, closeMicrophone) { voice.say(frame.lines) }
    }

    fun tapPlayTake(frame: SpokenFrame, closeMicrophone: suspend () -> Unit) {
        startOrStop(recorder.isSounding.value, closeMicrophone) { recorder.play(TakeName.OfFrame(frame.text)) }
    }

    fun silenceOwn() {
        starting?.cancel()
        started?.stopIfLatest()
    }

    fun silence() {
        starting?.cancel()
        voice.stop()
        recorder.stopPlaying()
    }

    private fun startOrStop(wasSounding: Boolean, closeMicrophone: suspend () -> Unit, start: () -> PhoneSound) {
        silence()
        if (wasSounding) return
        starting = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            closeMicrophone()
            started = start()
        }
    }
}
