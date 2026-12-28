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
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.emm.mygame.Destination
import com.emm.mygame.account.InPlayerLanguage
import com.emm.mygame.account.PlayerLanguageIntent
import com.emm.mygame.account.PlayerLanguageUiState
import com.emm.mygame.account.PlayerLanguageViewModel
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.network.platform.SessionEnds
import com.emm.mygame.feature.shell.bar.AppNavigationBar
import com.emm.mygame.feature.shell.bar.Tab
import kotlinx.coroutines.flow.Flow
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Instant

@Composable
internal fun AppNavigation(
    reminderTaps: Flow<Unit>,
    mailedLinks: Flow<Destination.MailedLink>,
    modifier: Modifier = Modifier,
    backStack: NavBackStack<NavKey> = rememberBackStack(Destination.SignIn(isSessionEnded = false)),
    reads: ShellReadsViewModel = koinViewModel(),
    barLanguage: PlayerLanguageViewModel = koinViewModel(),
) {
    val links: NavigationLinks = retain { NavigationLinks() }
    val recorder: PhoneRecorder = koinInject()
    val navigator: Navigator = remember(backStack, links, recorder) { Navigator(backStack, links, recorder) }
    val sessionEnds: SessionEnds = koinInject()
    val learners: LearnerRepository = koinInject()
    NavigatorEventsEffect(
        navigator = navigator,
        sessionEnds = sessionEnds,
        reminderTaps = reminderTaps,
        mailedLinks = mailedLinks,
    )
    val shown: NavKey? = backStack.lastOrNull()
    LifecycleStartEffect(reads, shown) {
        reads.onIntent(ShellReadsIntent.ScreenShown(follow = shown.learnerFollow()))
        onStopOrDispose { reads.onIntent(ShellReadsIntent.ScreenHidden) }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
    ) {
        AppScreens(
            navigator = navigator,
            backStack = backStack,
            serverNow = reads::now,
            modifier = Modifier.weight(1f),
        )
        val isSessionOpen: Boolean = shown.isSignedIn()
        LaunchedEffect(barLanguage, isSessionOpen) {
            if (isSessionOpen) return@LaunchedEffect
            barLanguage.onIntent(PlayerLanguageIntent.SessionClosed)
        }
        val bar: PlayerLanguageUiState by barLanguage.state.collectAsStateWithLifecycle()
        val learner: State<LearnerSnapshot?> = learners.learner.collectAsStateWithLifecycle()
        InPlayerLanguage(language = bar.language.takeIf { isSessionOpen }) {
            navigator.openTab?.let { open: Tab ->
                AppNavigationBar(open = open, learner = learner.value, onTabOpen = navigator::openTab)
            }
        }
    }
}

@Composable
private fun NavigatorEventsEffect(
    navigator: Navigator,
    sessionEnds: SessionEnds,
    reminderTaps: Flow<Unit>,
    mailedLinks: Flow<Destination.MailedLink>,
) {
    LaunchedEffect(navigator) {
        navigator.followSessionEnds(sessionEnds.ended)
    }
    LaunchedEffect(navigator) {
        navigator.followUnreadableTokens(sessionEnds.tokenUnreadable)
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
    navigator: Navigator,
    backStack: NavBackStack<NavKey>,
    serverNow: () -> Instant?,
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
            signedOutEntries(navigator)
            signedInEntries(navigator, serverNow)
        },
        modifier = modifier,
    )
}

private fun EntryProviderScope<NavKey>.signedInEntries(navigator: Navigator, serverNow: () -> Instant?) {
    homeEntry(navigator)
    reviewTabEntry(navigator)
    meEntry(navigator)
    settingsEntry(navigator)
    wordListEntry(navigator)
    placementEntry(navigator)
    lessonWordsEntry(navigator)
    studyAgainEntry(navigator)
    practiceEntry(navigator)
    practiceMissedEntry(navigator)
    talkEntry(navigator)
    callEntry(navigator, serverNow)
    lessonsTextEntry(navigator)
    reviewEntry(navigator)
    lessonReviewsEntry(navigator)
}

private fun NavKey?.isSignedIn(): Boolean = when (this as? Destination) {
    null,
    is Destination.SignIn,
    Destination.SignUp,
    Destination.ForgotPassword,
    is Destination.MailedLink,
    -> false
    Destination.Home,
    Destination.ReviewTab,
    is Destination.LessonWords,
    is Destination.LessonReviews,
    is Destination.StudyAgain,
    Destination.Practice,
    is Destination.PracticeMissed,
    Destination.Talk,
    Destination.Call,
    is Destination.LessonsText,
    Destination.Review,
    Destination.Me,
    Destination.Settings,
    is Destination.WordList,
    Destination.Placement,
    -> true
}
