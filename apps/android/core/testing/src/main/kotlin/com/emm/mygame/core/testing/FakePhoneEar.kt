package com.emm.mygame.core.testing

import com.emm.mygame.core.model.voice.EarClosing
import com.emm.mygame.core.model.voice.EarSupport
import com.emm.mygame.core.model.voice.Hearing
import com.emm.mygame.core.model.voice.PhoneEar
import kotlin.time.Duration
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class FakePhoneEar(private val support: EarSupport) : PhoneEar {

    private var session: Channel<Hearing>? = null

    private val _longests: MutableList<Duration> = mutableListOf()

    val isListening: Boolean
        get() = session != null

    val longests: List<Duration>
        get() = _longests.toList()

    var englishAsks: Int = 0
        private set

    fun hear(text: String) {
        session?.trySend(Hearing.WordsSoFar(text))
    }

    fun close(cause: EarClosing) {
        session?.trySend(Hearing.Closed(cause))
        session?.close()
    }

    override suspend fun support(): EarSupport = support

    override suspend fun askForEnglish() {
        englishAsks += 1
    }

    override fun listen(longest: Duration): Flow<Hearing> = flow {
        val opened: Channel<Hearing> = Channel(Channel.UNLIMITED)
        session = opened
        _longests += longest
        try {
            emitAll(opened.consumeAsFlow())
        } finally {
            if (session === opened) session = null
        }
    }
}
