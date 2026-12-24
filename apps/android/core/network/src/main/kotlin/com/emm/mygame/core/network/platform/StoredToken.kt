package com.emm.mygame.core.network.platform

internal sealed interface StoredToken {

    data class Held(val token: String) : StoredToken

    data object Absent : StoredToken

    data object Unreadable : StoredToken
}
