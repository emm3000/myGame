package com.emm.mygame.core.designsystem.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.art.MyGameIcon
import com.emm.mygame.core.designsystem.art.MyGameIcons
import com.emm.mygame.core.designsystem.control.MyGameTextTarget
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.PreviewMyGame

@Composable
fun MyGameCloseButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    MyGameTextTarget(
        isEnabled = true,
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = label },
    ) {
        MyGameIcon(icon = MyGameIcons.cross, tint = MyGameTheme.colors.ink)
    }
}

@PreviewMyGame
@Composable
private fun MyGameCloseButtonPreview() {
    MyGamePreviewSurface {
        MyGameCloseButton(label = "Close", onClick = {})
    }
}
