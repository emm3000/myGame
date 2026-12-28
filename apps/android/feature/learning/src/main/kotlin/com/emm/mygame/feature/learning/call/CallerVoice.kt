package com.emm.mygame.feature.learning.call

import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.PhoneVoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal class CallerVoice(private val voice: PhoneVoice, private val scope: CoroutineScope) {

    private var sound: PhoneSound? = null

    private var saying: Job? = null

    val canSpeak: Boolean
        get() = voice.canSpeak.value

    fun say(line: String, onEnd: (wasHeard: Boolean) -> Unit) {
        stop()
        sound = voice.say(listOf(line))
        saying = scope.launch {
            voice.isSaying.first { isSaying: Boolean -> !isSaying }
            onEnd(voice.hasSaidAll)
        }
    }

    fun stop() {
        saying?.cancel()
        sound?.stopIfLatest()
    }
}
