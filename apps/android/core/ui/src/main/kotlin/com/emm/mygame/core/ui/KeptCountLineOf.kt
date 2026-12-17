package com.emm.mygame.core.ui

import com.emm.mygame.core.designsystem.text.MyGameLabel

fun PlayerCopy.keptCountLineOf(count: Int): MyGameLabel = chrome(R.string.ui_kept_words, "count" to count)
