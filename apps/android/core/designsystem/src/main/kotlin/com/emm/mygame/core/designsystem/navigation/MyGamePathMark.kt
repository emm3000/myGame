package com.emm.mygame.core.designsystem.navigation

import androidx.compose.ui.graphics.vector.ImageVector

sealed interface MyGamePathMark {

    data class Number(val number: Int, val spoken: String) : MyGamePathMark

    data class Symbol(val icon: ImageVector) : MyGamePathMark
}
