package com.emm.mygame.core.designsystem.navigation

import androidx.compose.ui.graphics.vector.ImageVector

sealed interface MyGamePathMark {

    val spoken: String?

    data class Number(val number: Int, override val spoken: String) : MyGamePathMark

    data class Symbol(val icon: ImageVector, override val spoken: String?) : MyGamePathMark
}
