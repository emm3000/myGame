package com.emm.mygame.feature.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fitInside
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.WindowInsetsRulers
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.navigation.MyGameBackLink
import com.emm.mygame.core.designsystem.navigation.MyGameHeader
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.frameHeaderTurn

@Composable
fun FramedScreen(
    kind: FrameKind,
    navigation: ShellNavigation,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val framedInsets: WindowInsets =
        if (kind.hasHeader()) WindowInsets.ime.union(WindowInsets.statusBars) else WindowInsets.ime
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .semantics { isTraversalGroup = true },
    ) {
        if (kind.hasHeader()) FrameHeader(navigation = navigation)
        Box(
            modifier = Modifier
                .weight(1f)
                .fitInside(WindowInsetsRulers.Ime.current)
                .consumeWindowInsets(framedInsets),
        ) {
            content()
        }
    }
}

private fun FrameKind.hasHeader(): Boolean = when (this) {
    FrameKind.Home, FrameKind.Lesson -> false
    FrameKind.Door, FrameKind.Task -> true
}

@Composable
private fun FrameHeader(navigation: ShellNavigation) {
    MyGameHeader(
        modifier = Modifier
            .statusBarsPadding()
            .padding(horizontal = MyGameSpacing.step4)
            .frameHeaderTurn(),
    ) {
        if (navigation.isOnTabRoot) return@MyGameHeader
        MyGameBackLink(
            label = chromeResource(navigation.tabUnder.label),
            isEnabled = navigation.areLinksEnabled,
            onClick = { navigation.onTabOpen(navigation.tabUnder) },
        )
    }
}
