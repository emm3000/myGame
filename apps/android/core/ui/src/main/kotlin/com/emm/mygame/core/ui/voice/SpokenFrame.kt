package com.emm.mygame.core.ui.voice

data class SpokenFrame(val wordBefore: String?, val text: String) {

    val lines: List<String>
        get() = listOfNotNull(wordBefore, text)
}
