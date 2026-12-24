package com.emm.mygame.feature.account.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.account.PlayerLanguageReader
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SessionRepository
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.talk.FinishedTalks
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.reminder.ReminderNotifications
import com.emm.mygame.core.model.reminder.StudyReminderChoice
import com.emm.mygame.core.model.reminder.StudyReminderSettings
import com.emm.mygame.core.model.theme.ThemePick
import com.emm.mygame.core.model.theme.ThemeSettings
import com.emm.mygame.core.testing.FakeFinishedTalks
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakePlayerLanguageReader
import com.emm.mygame.core.testing.FakeReminderNotifications
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.core.testing.FakeStudyReminderSettings
import com.emm.mygame.core.testing.FakeThemeSettings
import com.emm.mygame.feature.account.accountBindings
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val SIGN_OUT: String = "Salir"
private const val SPANISH_CHOICE: String = "Español: una traducción junto a cada palabra nueva"
private const val NONE_CHOICE: String = "Ninguno: todo en inglés, con definiciones en inglés"
private const val LIGHT_CHOICE: String = "Claro"
private const val DARK_CHOICE: String = "Oscuro"
private const val NOTICE_TITLE: String = "Confirma tu correo"
private const val RETRY: String = "Volver a intentarlo"
private const val REMINDER: String = "Recordatorio de estudio"
private val middayOfTheStart: Instant = Instant.parse("2026-12-28T12:00:00Z")
private val talksLine: SemanticsMatcher = hasText("Charlas terminadas", substring = true)
private val rows: List<String> = listOf(
    "Activa un recordatorio de estudio",
    "Tema",
    LIGHT_CHOICE,
    DARK_CHOICE,
    "Idioma de ayuda",
    SPANISH_CHOICE,
    NONE_CHOICE,
    REMINDER,
    SIGN_OUT,
)

@RunWith(RobolectricTestRunner::class)
class SettingsRouteTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val sessions: FakeSessionRepository = FakeSessionRepository()

    private val heldScaffold: MutableStateFlow<PlayerScaffold?> = MutableStateFlow(PlayerScaffold.Spanish)

    private val themes: FakeThemeSettings = FakeThemeSettings(ThemePick.System)

    private val talks: FakeFinishedTalks = FakeFinishedTalks()

    private val learners: FakeLearnerRepository = FakeLearnerRepository()

    private val verifiedSession: RestoreResult =
        RestoreResult.SignedIn(SignedInPlayer("ines@example.com", true, PlayerScaffold.Spanish))

    private val unverifiedSession: RestoreResult =
        RestoreResult.SignedIn(SignedInPlayer("ines@example.com", false, PlayerScaffold.Spanish))

    private var signingOuts: Int = 0

    private var signedOuts: Int = 0

    private val reminders: FakeStudyReminderSettings = FakeStudyReminderSettings(StudyReminderChoice.firstChoice)

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            accountBindings,
            module {
                single<SessionRepository> { sessions }
                single<PlayerLanguageReader> { FakePlayerLanguageReader(scaffold = heldScaffold) }
                single<StudyReminderSettings> { reminders }
                single<ReminderNotifications> { FakeReminderNotifications(areAllowed = true, canAsk = true) }
                single<LearnerRepository> { learners }
                single<ThemeSettings> { themes }
                single<FinishedTalks> { talks }
            },
        )
    }

    private val route: @Composable () -> Unit = {
        KoinIsolatedContext(context = graph) {
            MyGameTheme {
                SettingsRoute(
                    rememberNotificationAsk = { { } },
                    navigation = SettingsNavigation(
                        onNotificationSettingsOpen = {},
                        onSigningOut = { signingOuts += 1 },
                        onSignedOut = { signedOuts += 1 },
                    ),
                )
            }
        }
    }

    private fun shownSettings(): StateRestorationTester {
        sessions.answerRestore(verifiedSession)
        val restoration: StateRestorationTester = StateRestorationTester(composeRule)
        restoration.setContent(route)
        composeRule.waitUntil { composeRule.onAllNodes(hasText(SIGN_OUT)).fetchSemanticsNodes().isNotEmpty() }
        return restoration
    }

    private fun choice(label: String): SemanticsNodeInteraction =
        composeRule.onNode(isSelectable() and hasText(label)).performScrollTo()

    private fun tapSignOut() {
        composeRule.onNode(hasText(SIGN_OUT) and hasClickAction()).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `draws the help language the player's language holds over the one the session read`() {
        heldScaffold.value = PlayerScaffold.None

        shownSettings()

        choice(NONE_CHOICE).assertIsSelected()
        choice(SPANISH_CHOICE).assertIsNotSelected()
    }

    @Test
    fun `draws the stored theme and stores the one the player taps`() {
        themes.choose(ThemePick.Dark)
        shownSettings()

        choice(LIGHT_CHOICE).performClick()
        composeRule.waitForIdle()

        assertEquals(ThemePick.Light, themes.pick.value)
        choice(LIGHT_CHOICE).assertIsSelected()
        choice(DARK_CHOICE).assertIsNotSelected()
    }

    @Test
    fun `calls onSigningOut once when the screen is rebuilt mid-sign-out`() {
        val restoration: StateRestorationTester = shownSettings()
        tapSignOut()

        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        assertEquals(1, signingOuts)
    }

    @Test
    fun `calls onSignedOut once the session has ended`() {
        shownSettings()
        sessions.answerSignOut()

        tapSignOut()

        assertEquals(1, signedOuts)
    }

    @Test
    fun `Settings shown once sends one session read`() {
        composeRule.setContent(route)
        composeRule.waitForIdle()

        assertEquals(1, sessions.restoreCount)
    }

    @Test
    fun `draws the notice from the one session read`() {
        sessions.answerRestore(unverifiedSession)

        composeRule.setContent(route)
        composeRule.waitForIdle()

        composeRule.onNode(hasText(NOTICE_TITLE)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `no row of Settings moves when the session read answers an unconfirmed email`() {
        assertRowsStayWhen(unverifiedSession)
    }

    @Test
    fun `no row of Settings moves when the session read fails`() {
        assertRowsStayWhen(RestoreResult.Unreachable)
    }

    @Test
    fun `no row of Settings moves when the session read answers before the phone holds a help language`() {
        heldScaffold.value = null

        assertRowsStayWhen(unverifiedSession)
    }

    @Test
    fun `Settings draws no row until the talks are read, so none moves for their line`() {
        talks.startPeriod(middayOfTheStart)
        talks.add(TalkTask.DailyUpdate, middayOfTheStart)
        talks.holdLog()
        learners.hold(nothingDue)
        sessions.answerRestore(verifiedSession)
        composeRule.setContent(route)
        composeRule.waitForIdle()
        val whileReading: Map<String, Dp> = rowTops()

        talks.answerLog()
        composeRule.waitForIdle()

        assertEquals(listOf(emptySet(), rows.toSet()), listOf(whileReading.keys, rowTops().keys))
        assertTalksBetween("Tema", "Idioma de ayuda")
    }

    @Test
    fun `before the 30 days start no line of the talks is drawn`() {
        shownSettings()

        composeRule.onNode(talksLine).assertDoesNotExist()
    }

    @Test
    fun `no row of Settings moves when a review falls due while it is open`() {
        learners.hold(nothingDue)
        shownSettings()
        val beforeTheReview: Map<String, Dp> = rowTops()

        learners.hold(twoReviewsDue)
        composeRule.waitForIdle()

        assertEquals(beforeTheReview, rowTops())
    }

    @Test
    fun `no row from the theme to the reminder moves when it is turned off after a review fell due`() {
        reminders.choose(StudyReminderChoice.firstChoice.copy(isOn = true))
        learners.hold(nothingDue)
        shownSettings()
        learners.hold(twoReviewsDue)
        val reminder: SemanticsNodeInteraction =
            composeRule.onNode(hasText(REMINDER) and isToggleable()).performScrollTo()
        val whileOn: Map<String, Dp> = rowTops() - SIGN_OUT

        reminder.performClick()
        composeRule.waitForIdle()

        assertEquals(false, reminders.choice.value.isOn)
        assertEquals(whileOn, rowTops() - SIGN_OUT)
    }

    @Test
    fun `no row of Settings moves on the return from the background after a review fell due`() {
        val screenOwner = ScreenOwner()
        learners.hold(nothingDue)
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides screenOwner) { route() }
        }
        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.RESUMED) }
        composeRule.waitForIdle()
        val beforeTheReview: Map<String, Dp> = rowTops()
        learners.hold(twoReviewsDue)

        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.CREATED) }
        composeRule.runOnIdle { screenOwner.move(Lifecycle.State.RESUMED) }
        composeRule.waitForIdle()

        assertEquals(rows.toSet(), beforeTheReview.keys)
        assertEquals(beforeTheReview, rowTops())
    }

    @Test
    fun `no row of Settings moves when the learner is first read while it is open`() {
        shownSettings()
        val beforeTheLearner: Map<String, Dp> = rowTops()

        learners.hold(nothingDue)
        composeRule.waitForIdle()

        assertEquals(beforeTheLearner, rowTops())
    }

    @Test
    @Config(qualifiers = "es-w360dp-h640dp")
    fun `no row moves at the foot of Settings when the session read answers a confirmed email`() {
        assertRowsStayAtTheFootWhen(verifiedSession)
    }

    @Test
    @Config(fontScale = 2.0f, qualifiers = "es-w360dp-h640dp")
    fun `no row moves at the foot of Settings when a confirmed email is read at double font`() {
        assertRowsStayAtTheFootWhen(verifiedSession)
    }

    @Test
    @Config(fontScale = 2.0f, qualifiers = "es-w360dp-h640dp")
    fun `no row moves at the foot of Settings when an unconfirmed email is read at double font`() {
        assertRowsStayAtTheFootWhen(unverifiedSession)
    }

    @Test
    @Config(qualifiers = "es-w360dp-h640dp")
    fun `no row moves at the foot of Settings when a retry answers a confirmed email`() {
        composeRule.setContent(route)
        answerEveryWaitingRead(RestoreResult.Unreachable)
        scrollToTheFoot()
        val onTheError: Map<String, Dp> = rowTops()

        composeRule.onNode(hasText(RETRY)).performClick()
        sessions.answerRestore(verifiedSession)
        letTheSkeletonGo()

        assertEquals(onTheError, rowTops())
    }

    @Test
    fun `an unconfirmed account whose session read failed sees the notice once a retry answers`() {
        composeRule.setContent(route)
        composeRule.waitForIdle()
        answerEveryWaitingRead(RestoreResult.Unreachable)

        composeRule.onNode(hasText(RETRY)).performScrollTo().performClick()
        sessions.answerRestore(unverifiedSession)
        composeRule.waitForIdle()

        composeRule.onNode(hasText(NOTICE_TITLE)).performScrollTo().assertIsDisplayed()
    }

    private fun assertTalksBetween(above: String, below: String) {
        val top: Dp = composeRule.onNode(talksLine).getUnclippedBoundsInRoot().top
        val tops: Map<String, Dp> = rowTops()
        val isBetween: Boolean = top > tops.getValue(above) && top < tops.getValue(below)
        assertTrue("the talks stand between $above and $below", isBetween)
    }

    private fun assertRowsStayWhen(answer: RestoreResult) {
        learners.hold(nothingDue)
        composeRule.setContent(route)
        composeRule.waitForIdle()
        val whileReading: Map<String, Dp> = rowTops()

        answerEveryWaitingRead(answer)

        assertEquals(rows.toSet(), rowTops().keys)
        assertEquals(whileReading, rowTops())
    }

    private fun assertRowsStayAtTheFootWhen(answer: RestoreResult) {
        composeRule.setContent(route)
        letTheSkeletonShow()
        scrollToTheFoot()
        val whileReading: Map<String, Dp> = rowTops()

        answerEveryWaitingRead(answer)

        assertEquals(whileReading, rowTops())
    }

    private fun scrollToTheFoot() {
        composeRule.onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { scroll ->
            scroll(0f, PAST_THE_FOOT)
        }
        composeRule.waitForIdle()
    }

    private fun answerEveryWaitingRead(answer: RestoreResult) {
        composeRule.waitForIdle()
        repeat(sessions.restoreCount) { sessions.answerRestore(answer) }
        letTheSkeletonGo()
    }

    private fun letTheSkeletonShow() {
        composeRule.mainClock.advanceTimeBy(SKELETON_SHOWN_MILLIS)
        composeRule.waitForIdle()
    }

    private fun letTheSkeletonGo() {
        composeRule.mainClock.advanceTimeBy(SKELETON_GONE_MILLIS)
        composeRule.waitForIdle()
    }

    private fun rowTops(): Map<String, Dp> = rows
        .filter { row: String -> composeRule.onAllNodes(hasText(row)).fetchSemanticsNodes().isNotEmpty() }
        .associateWith { row: String -> composeRule.onNode(hasText(row)).getUnclippedBoundsInRoot().top }

    private class ScreenOwner : LifecycleOwner {

        private val registry: LifecycleRegistry = LifecycleRegistry.createUnsafe(this)

        override val lifecycle: Lifecycle
            get() = registry

        fun move(state: Lifecycle.State) {
            registry.currentState = state
        }
    }

    private companion object {
        const val PAST_THE_FOOT: Float = 10_000f
        const val SKELETON_SHOWN_MILLIS: Long = 1_000
        const val SKELETON_GONE_MILLIS: Long = 2_000
    }
}
