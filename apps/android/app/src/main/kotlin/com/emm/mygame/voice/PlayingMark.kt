package com.emm.mygame.voice

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class PlayingMark {

    private val _isSounding: MutableStateFlow<Boolean> = MutableStateFlow(false)

    val isSounding: StateFlow<Boolean> = _isSounding.asStateFlow()

    private var lastRequest: Int = 0

    @Synchronized
    fun newRequest(): Int {
        lastRequest += 1
        _isSounding.value = false
        return lastRequest
    }

    @Synchronized
    fun isLatest(request: Int): Boolean = request == lastRequest

    @Synchronized
    fun started(request: Int) {
        if (request == lastRequest) _isSounding.value = true
    }

    @Synchronized
    fun ended(request: Int) {
        if (request == lastRequest) _isSounding.value = false
    }
}
