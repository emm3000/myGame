package com.emm.mygame.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mygame.account.InPlayerLanguage
import com.emm.mygame.account.PlayerLanguageUiState
import com.emm.mygame.account.PlayerLanguageViewModel
import com.emm.mygame.feature.shell.FrameKind
import com.emm.mygame.feature.shell.FramedScreen
import com.emm.mygame.feature.shell.ShellNavigation
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun SignedInFrame(
    kind: FrameKind,
    navigator: Navigator,
    modifier: Modifier = Modifier,
    frameLanguage: PlayerLanguageViewModel = koinViewModel(),
    content: @Composable () -> Unit,
) {
    val framed: PlayerLanguageUiState by frameLanguage.state.collectAsStateWithLifecycle()
    InPlayerLanguage(language = framed.language) {
        FramedScreen(
            kind = kind,
            navigation = shellNavigationOf(navigator),
            modifier = modifier,
            content = content,
        )
    }
}

private fun shellNavigationOf(navigator: Navigator): ShellNavigation = ShellNavigation(
    tabUnder = navigator.tabUnder,
    isOnTabRoot = navigator.isOnTabRoot,
    areLinksEnabled = navigator.areLinksEnabled,
    onTabOpen = navigator::openTab,
)
