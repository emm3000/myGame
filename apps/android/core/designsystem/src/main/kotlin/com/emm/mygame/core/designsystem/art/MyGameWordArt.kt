package com.emm.mygame.core.designsystem.art

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import com.emm.mygame.core.designsystem.R
import com.emm.mygame.core.designsystem.frame.MyGameBlock
import com.emm.mygame.core.designsystem.frame.MyGameBlockHue
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.PreviewMyGame

@Composable
fun MyGameWordArt(@DrawableRes silhouette: Int, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(silhouette),
        contentDescription = null,
        colorFilter = ColorFilter.tint(MyGameTheme.colors.onBlock),
        modifier = modifier,
    )
}

@PreviewMyGame
@Composable
private fun MyGameWordArtPreview() {
    MyGamePreviewSurface {
        MyGameBlock(hue = MyGameBlockHue.Mint) {
            MyGameWordArt(silhouette = R.drawable.designsystem_word_farm)
        }
    }
}
