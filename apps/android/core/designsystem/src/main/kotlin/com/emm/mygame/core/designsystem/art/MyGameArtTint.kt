package com.emm.mygame.core.designsystem.art

import androidx.compose.ui.graphics.Color
import com.emm.mygame.core.designsystem.theme.MyGameColors

enum class MyGameArtTint {
    None,
    SurfaceSunken,
    OnBlock,
}

internal fun MyGameColors.tintOf(tint: MyGameArtTint): Color? = when (tint) {
    MyGameArtTint.None -> null
    MyGameArtTint.SurfaceSunken -> surfaceSunken
    MyGameArtTint.OnBlock -> onBlock
}
