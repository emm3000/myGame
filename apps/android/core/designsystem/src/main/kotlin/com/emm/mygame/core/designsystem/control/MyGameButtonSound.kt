package com.emm.mygame.core.designsystem.control

import com.emm.mygame.core.designsystem.text.MyGameLabel

data class MyGameButtonSound(val label: MyGameLabel, val isRunning: Boolean, val mark: Mark) {

    sealed interface Mark {

        data object Sounding : Mark

        data class Recording(val timeLeft: String) : Mark
    }
}
