package com.emm.mygame.core.designsystem.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.PreviewMyGame

@Composable
fun MyGameHeader(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier.fillMaxWidth().heightIn(min = MyGameSizes.control),
    ) {
        content()
    }
}

@PreviewMyGame
@Composable
private fun MyGameHeaderPreview() {
    MyGamePreviewSurface {
        MyGameHeader {
            MyGameBackLink(label = "Home", isEnabled = true, onClick = {})
        }
    }
}
