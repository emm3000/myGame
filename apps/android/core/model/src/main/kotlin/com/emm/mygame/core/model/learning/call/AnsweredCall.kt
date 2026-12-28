package com.emm.mygame.core.model.learning.call

data class AnsweredCall(val id: CallId, val phrases: List<CallPhrase>, val firstLine: String)
