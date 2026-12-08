package com.emm.mygame.feature.school.words

import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.feature.school.words.LessonWordsUiState.Sounding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class LessonSounds(private val voice: PhoneVoice, private val recorder: PhoneRecorder) {

    val canListen: Boolean
        get() = voice.canSpeak.value

    val sounding: Sounding?
        get() = when {
            voice.isSounding.value -> Sounding.Voice
            recorder.isSounding.value -> Sounding.Take
            else -> null
        }

    fun followIn(scope: CoroutineScope, draw: () -> Unit) {
        listOf(voice.canSpeak, voice.isSounding, recorder.isSounding).forEach { heard: StateFlow<Boolean> ->
            scope.launch { heard.collect { draw() } }
        }
    }

    fun tapListen(word: TownSnapshot.WordReading) {
        val wasSounding: Boolean = voice.isSounding.value
        silence()
        if (!wasSounding) voice.say(word.spokenLines())
    }

    fun tapPlayTake(word: TownSnapshot.WordReading) {
        val wasSounding: Boolean = recorder.isSounding.value
        silence()
        if (!wasSounding) recorder.play(word.frameText())
    }

    fun silence() {
        voice.stop()
        recorder.stopPlaying()
    }
}
