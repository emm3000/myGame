package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.ExampleId

data class CallExample(val id: ExampleId, val kind: ReplyKind, val phrases: List<CallPhrase>, val turn: CallTurn) {
    init {
        require(phrases.containsAll(turn.unsaid)) { "An unsaid phrase is one the call asks for: ${id.value}" }
    }
}
