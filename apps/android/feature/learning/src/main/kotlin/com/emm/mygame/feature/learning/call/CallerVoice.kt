package com.emm.mygame.feature.learning.call

import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.PhoneVoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

internal class CallerVoice(private val voice: PhoneVoice, private val scope: CoroutineScope) {

    private var sound: PhoneSound? = null

    private var saying: Job? = null

    fun say(line: String, onEnd: (wasHeard: Boolean) -> Unit) {
        stop()
        sound = voice.say(listOf(line))
        saying = scope.launch {
            val wasHeard: Boolean = voice.awaitStart()
            voice.isSaying.first { isSaying: Boolean -> !isSaying }
            onEnd(wasHeard)
        }
    }

    fun stop() {
        saying?.cancel()
        sound?.stopIfLatest()
    }
}

private suspend fun PhoneVoice.awaitStart(): Boolean =
    merge(isSounding.filter { isSounding: Boolean -> isSounding }, isSaying.filter { isSaying: Boolean -> !isSaying })
        .first()
