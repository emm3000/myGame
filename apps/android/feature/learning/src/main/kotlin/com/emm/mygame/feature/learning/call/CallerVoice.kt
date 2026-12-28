package com.emm.mygame.feature.learning.call

import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.PhoneVoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

internal class CallerVoice(private val voice: PhoneVoice, private val scope: CoroutineScope) {

    private var sound: PhoneSound? = null

    private var saying: Job? = null

    val canSpeak: Boolean
        get() = voice.canSpeak.value

    fun say(line: String, onEnd: () -> Unit) {
        stop()
        sound = voice.say(listOf(line))
        saying = scope.launch {
            voice.awaitEnd()
            onEnd()
        }
    }

    fun stop() {
        saying?.cancel()
        sound?.stopIfLatest()
    }
}

private suspend fun PhoneVoice.awaitEnd() {
    val isMissing = canSpeak.filter { canSpeak: Boolean -> !canSpeak }
    val hasSounded = isSounding.dropWhile { isSounding: Boolean -> !isSounding }
        .filter { isSounding: Boolean -> !isSounding }
    merge(isMissing, hasSounded).first()
}
