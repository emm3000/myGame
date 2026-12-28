package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.call.CallPhrase

fun threeCallPhrases(): List<CallPhrase> = listOf(
    CallPhrase(WordId("word-128"), text = "find out", meaning = "averiguar"),
    CallPhrase(WordId("word-151"), text = "come up", meaning = "idear"),
    CallPhrase(WordId("word-227"), text = "turn out", meaning = "resultar"),
)
