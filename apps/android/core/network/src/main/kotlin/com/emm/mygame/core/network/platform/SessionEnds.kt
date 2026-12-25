package com.emm.mygame.core.network.platform

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

class SessionEnds {

    private val endReports: Channel<Unit> = Channel(Channel.CONFLATED)

    private val unreadableReports: Channel<Unit> = Channel(Channel.CONFLATED)

    val ended: Flow<Unit> = endReports.receiveAsFlow()

    val tokenUnreadable: Flow<Unit> = unreadableReports.receiveAsFlow()

    internal fun report() {
        endReports.trySend(Unit)
    }

    internal fun reportUnreadableToken() {
        unreadableReports.trySend(Unit)
    }
}
