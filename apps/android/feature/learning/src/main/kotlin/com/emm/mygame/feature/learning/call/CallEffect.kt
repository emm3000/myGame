package com.emm.mygame.feature.learning.call

sealed interface CallEffect {

    data object Left : CallEffect
}
