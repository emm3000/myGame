package com.emm.mygame.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.retain
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.emm.mygame.AppDependencies
import com.emm.mygame.Destination
import com.emm.mygame.account.InPlayerLanguage
import com.emm.mygame.account.PlayerLanguageIntent
import com.emm.mygame.account.PlayerLanguageUiState
import com.emm.mygame.account.PlayerLanguageViewModel
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.town.HeldTown
import com.emm.mygame.core.model.town.TownReader
import com.emm.mygame.core.network.platform.SessionEnds
import com.emm.mygame.feature.account.verification.VerificationBannerRoute
import com.emm.mygame.feature.shell.bar.AppNavigationBar
import com.emm.mygame.feature.shell.bar.Tab
import kotlinx.coroutines.flow.Flow
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun AppNavigation(
    dependencies: AppDependencies,
    reminderTaps: Flow<Unit>,
    mailedLinks: Flow<Destination.MailedLink>,
    modifier: Modifier = Modifier,
    backStack: NavBackStack<NavKey> = rememberNavBackStack(Destination.SignIn(isSessionEnded = false)),
    follow: TownFollowViewModel = koinViewModel(),
    bannerLanguage: PlayerLanguageViewModel = koinViewModel(),
) {
    val links: NavigationLinks = retain { NavigationLinks() }
    val navigator: Navigator = remember(backStack, links) { Navigator(backStack, links) }
    val sessionEnds: SessionEnds = koinInject()
    val towns: TownReader = koinInject()
    NavigatorEventsEffect(
        navigator = navigator,
        sessionEnds = sessionEnds.ended,
        reminderTaps = reminderTaps,
        mailedLinks = mailedLinks,
    )
    val shown: NavKey? = backStack.lastOrNull()
    LifecycleStartEffect(follow, shown) {
        follow.onIntent(
            TownFollowIntent.ScreenShown(
                isLessonFinishFollowed = shown.isLessonFinishFollowed(),
                isTownReadOnOpen = shown.isTownReadOnOpen(),
            ),
        )
        onStopOrDispose { follow.onIntent(TownFollowIntent.ScreenHidden) }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
    ) {
        AppScreens(
            dependencies = dependencies,
            navigator = navigator,
            backStack = backStack,
            onTaskAnswer = { follow.onIntent(TownFollowIntent.TaskAnswered) },
            modifier = Modifier.weight(1f),
        )
        val isSessionOpen: Boolean = shown.isSignedIn()
        LaunchedEffect(bannerLanguage, isSessionOpen) {
            if (isSessionOpen) return@LaunchedEffect
            bannerLanguage.onIntent(PlayerLanguageIntent.SessionClosed)
        }
        val banner: PlayerLanguageUiState by bannerLanguage.state.collectAsStateWithLifecycle()
        val held: State<HeldTown?> = towns.town.collectAsStateWithLifecycle()
        InPlayerLanguage(language = banner.language.takeIf { isSessionOpen }) {
            navigator.openTab?.let { open: Tab ->
                AppNavigationBar(open = open, town = held.value?.town, onTabOpen = navigator::openTab)
            }
            VerificationBannerRoute(sessions = dependencies.sessions, isSessionOpen = isSessionOpen)
        }
    }
}

@Composable
private fun NavigatorEventsEffect(
    navigator: Navigator,
    sessionEnds: Flow<Unit>,
    reminderTaps: Flow<Unit>,
    mailedLinks: Flow<Destination.MailedLink>,
) {
    LaunchedEffect(navigator) {
        navigator.followSessionEnds(sessionEnds)
    }
    LaunchedEffect(navigator) {
        reminderTaps.collect { navigator.openReminder() }
    }
    LaunchedEffect(navigator) {
        mailedLinks.collect(navigator::openMailedLink)
    }
}

@Composable
private fun AppScreens(
    dependencies: AppDependencies,
    navigator: Navigator,
    backStack: NavBackStack<NavKey>,
    onTaskAnswer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavDisplay(
        backStack = backStack,
        onBack = navigator::back,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            signedOutEntries(dependencies, navigator)
            signedInEntries(dependencies, navigator, onTaskAnswer)
        },
        modifier = modifier,
    )
}

private fun EntryProviderScope<NavKey>.signedInEntries(
    dependencies: AppDependencies,
    navigator: Navigator,
    onTaskAnswer: () -> Unit,
) {
    todayEntry(navigator)
    namingEntry(navigator)
    townEntry(navigator)
    placeEntry(navigator)
    schoolEntry(navigator, onTaskAnswer)
    newsEntry(navigator)
    settingsEntry(dependencies, navigator)
    jobsEntry(navigator)
    placementEntry(navigator, onTaskAnswer)
    holdoutCheckEntry(navigator, onTaskAnswer)
    lessonWordsEntry(navigator)
    schoolTextEntry(navigator)
    reviewEntry(navigator, onTaskAnswer)
}

private fun NavKey?.isSignedIn(): Boolean = when (this as? Destination) {
    null,
    is Destination.SignIn,
    Destination.SignUp,
    Destination.ForgotPassword,
    is Destination.MailedLink,
    -> false
    Destination.Naming,
    Destination.Today,
    Destination.Town,
    is Destination.Place,
    Destination.School,
    Destination.Map,
    is Destination.LessonWords,
    is Destination.SchoolText,
    Destination.Review,
    Destination.News,
    Destination.Settings,
    Destination.Placement,
    is Destination.HoldoutCheck,
    -> true
}

private fun NavKey?.isLessonFinishFollowed(): Boolean = when (this as? Destination) {
    Destination.Naming,
    is Destination.SchoolText,
    Destination.Review,
    Destination.News,
    Destination.Settings,
    Destination.Placement,
    is Destination.HoldoutCheck,
    -> true
    null,
    is Destination.SignIn,
    Destination.SignUp,
    Destination.ForgotPassword,
    is Destination.MailedLink,
    Destination.Today,
    Destination.Town,
    is Destination.Place,
    Destination.School,
    Destination.Map,
    is Destination.LessonWords,
    -> false
}

private fun NavKey?.isTownReadOnOpen(): Boolean = when (this as? Destination) {
    is Destination.SchoolText,
    Destination.News,
    Destination.Placement,
    is Destination.HoldoutCheck,
    -> true
    null,
    is Destination.SignIn,
    Destination.SignUp,
    Destination.ForgotPassword,
    is Destination.MailedLink,
    Destination.Naming,
    Destination.Today,
    Destination.Town,
    is Destination.Place,
    Destination.School,
    Destination.Map,
    is Destination.LessonWords,
    Destination.Review,
    Destination.Settings,
    -> false
}
