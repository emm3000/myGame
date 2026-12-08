package com.emm.mygame.feature.school.words

import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.feature.school.words.LessonWordsUiState.Sounding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class LessonSounds(
    private val voice: PhoneVoice,
    private val recorder: PhoneRecorder,
    private val scope: CoroutineScope,
) {

    private var speaking: Job? = null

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

    fun tapListen(word: TownSnapshot.WordReading, closeMicrophone: suspend () -> Unit) {
        val wasSounding: Boolean = voice.isSounding.value
        silence()
        if (wasSounding) return
        speaking = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            closeMicrophone()
            voice.say(word.spokenLines())
        }
    }

    fun tapPlayTake(word: TownSnapshot.WordReading) {
        val wasSounding: Boolean = recorder.isSounding.value
        silence()
        if (!wasSounding) recorder.play(word.frameText())
    }

    fun silence() {
        speaking?.cancel()
        voice.stop()
        recorder.stopPlaying()
    }
}
