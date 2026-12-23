package com.emm.mygame.navigation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.Destination
import com.emm.mygame.FakeAppGraph
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.fakePortBindings
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RemovedDestinationNavigationTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val sessions: FakeSessionRepository = FakeSessionRepository()

    private val app: FakeAppGraph = FakeAppGraph(fakePortBindings(sessions = sessions))

    private var registry: SaveableStateRegistry? by mutableStateOf(registryOver(emptyMap()))

    private val session: RestoreResult =
        RestoreResult.SignedIn(
            SignedInPlayer("ines@example.com", isEmailVerified = true, scaffold = PlayerScaffold.Spanish),
        )

    private val homeTitle: SemanticsMatcher = isHeading() and hasText("Inicio")

    private val reviewTitle: SemanticsMatcher = isHeading() and hasText("Repaso")

    private val settingsTitle: SemanticsMatcher = isHeading() and hasText("Ajustes")

    private var shownStack: NavBackStack<NavKey>? = null

    @Test
    fun `a back stack the build before saved on Today opens on Home`() {
        restoringTheBuildBefore(Destination.Home)

        assertOnHomeAlone()
    }

    @Test
    fun `a back stack the build before saved on Learn opens on Home`() {
        restoringTheBuildBefore(Destination.Home, Destination.ReviewTab)

        assertOnHomeAlone()
    }

    @Test
    fun `a back stack the build before saved on Me opens on Home`() {
        restoringTheBuildBefore(Destination.Home, Destination.Settings)

        assertOnHomeAlone()
    }

    @Test
    fun `a back stack the build before saved on the reviews opens on Home`() {
        restoringTheBuildBefore(Destination.Home, Destination.Review)

        assertOnHomeAlone()
    }

    @Test
    fun `a back stack the build before saved on the placement opens on Home`() {
        restoringTheBuildBefore(Destination.Home, Destination.Placement)

        assertOnHomeAlone()
    }

    @Test
    fun `a back stack the build before saved on a lesson's words opens on Home`() {
        restoringTheBuildBefore(Destination.Home, Destination.ReviewTab, Destination.LessonWords(LessonId("lesson-1")))

        assertOnHomeAlone()
    }

    @Test
    fun `a back stack the build before saved on a lesson's reviews opens on Home`() {
        restoringTheBuildBefore(Destination.Home, Destination.LessonReviews(LessonId("lesson-1")))

        assertOnHomeAlone()
    }

    @Test
    fun `a back stack the build before saved on a text opens on Home`() {
        restoringTheBuildBefore(Destination.Home, Destination.ReviewTab, Destination.LessonsText(TextId("text-31")))

        assertOnHomeAlone()
    }

    @Test
    fun `a back stack saved on the Town tab opens on Home`() {
        restoring(listOf(Destination.Home, Destination.ReviewTab), mapOf(REVIEW_TAB to "$DESTINATION\$Town"))

        assertOnHomeAlone()
    }

    @Test
    fun `a back stack saved on the School tab opens on Home`() {
        restoring(listOf(Destination.Home, Destination.ReviewTab), mapOf(REVIEW_TAB to "$DESTINATION\$School"))

        assertOnHomeAlone()
    }

    @Test
    fun `a back stack saved on a place's page opens on Home`() {
        restoring(listOf(Destination.Home, Destination.ReviewTab), mapOf(REVIEW_TAB to "$DESTINATION\$Place"))

        assertOnHomeAlone()
    }

    @Test
    fun `a back stack whose destinations all exist opens the saved screen`() {
        restoring(listOf(Destination.Home, Destination.ReviewTab), renamed = emptyMap())

        waitFor(reviewTitle)
        assertEquals(listOf(Destination.Home, Destination.ReviewTab), shownStack?.toList())
    }

    @Test
    fun `a back stack saved on Settings as the Me tab's root opens Settings, with the Me tab lit`() {
        restoring(listOf(Destination.Home, Destination.Settings), renamed = emptyMap())

        waitFor(settingsTitle)
        composeRule.onNode(hasContentDescription("Yo") and isSelectable()).assertIsSelected()
    }

    @Test
    fun `back from a back stack saved on Settings as the Me tab's root opens Me, then Home`() {
        restoring(listOf(Destination.Home, Destination.Settings), renamed = emptyMap())
        waitFor(settingsTitle)

        val shownAfterEachBack: List<List<NavKey>?> = List(2) {
            composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
            composeRule.waitForIdle()
            shownStack?.toList()
        }

        assertEquals(
            listOf(listOf(Destination.Home, Destination.Me), listOf<NavKey>(Destination.Home)),
            shownAfterEachBack,
        )
    }

    private fun restoringTheBuildBefore(vararg shown: Destination) {
        val namesBefore: Map<String, String> =
            mapOf(HOME to "$DESTINATION\$Today", REVIEW_TAB to "$DESTINATION\$Lessons")
        restoring(shown.toList(), renamed = namesBefore.filterKeys { name: String -> shown.any { it.savedAs(name) } })
    }

    private fun Destination.savedAs(name: String): Boolean = javaClass.name == name

    private fun assertOnHomeAlone() {
        waitFor(homeTitle)
        assertEquals(listOf(Destination.Home), shownStack?.toList())
        assertEquals(0, sessions.signOutCount)
    }

    private fun restoring(shown: List<Destination>, renamed: Map<String, String>) {
        sessions.answerRestore(session)
        showTheApp()
        waitFor(homeTitle)
        composeRule.runOnIdle { checkNotNull(shownStack).addAll(shown.drop(1)) }
        composeRule.waitForIdle()
        val saved: Map<String, List<Any?>> = composeRule.runOnIdle { checkNotNull(registry).performSave() }
        renamed.forEach { (from: String, to: String) -> assertEquals(1, saved.renaming(from, to)) }

        registry = null
        composeRule.waitForIdle()
        sessions.answerRestore(session)
        registry = registryOver(saved)
        composeRule.waitForIdle()
    }

    private fun showTheApp() {
        composeRule.setContent {
            registry?.let { shown: SaveableStateRegistry ->
                CompositionLocalProvider(LocalSaveableStateRegistry provides shown) {
                    MyGameTheme {
                        KoinIsolatedContext(context = app.graph) {
                            AppNavigation(
                                reminderTaps = emptyFlow(),
                                mailedLinks = emptyFlow(),
                                backStack = rememberBackStack(Destination.SignIn(isSessionEnded = false))
                                    .also { stack: NavBackStack<NavKey> -> shownStack = stack },
                            )
                        }
                    }
                }
            }
        }
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        composeRule.waitUntil(WAIT_MILLIS) { composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private companion object {
        const val DESTINATION: String = "com.emm.mygame.Destination"
        const val HOME: String = "$DESTINATION\$Home"
        const val REVIEW_TAB: String = "$DESTINATION\$ReviewTab"
        const val WAIT_MILLIS: Long = 5_000
    }
}

private fun registryOver(saved: Map<String, List<Any?>>): SaveableStateRegistry =
    SaveableStateRegistry(restoredValues = saved, canBeSaved = { true })

private fun Any?.renaming(from: String, to: String): Int = when (this) {
    is Bundle -> renamingIn(from, to)
    is Map<*, *> -> values.sumOf { value: Any? -> value.renaming(from, to) }
    is List<*> -> sumOf { value: Any? -> value.renaming(from, to) }
    else -> 0
}

@Suppress("DEPRECATION")
private fun Bundle.renamingIn(from: String, to: String): Int = keySet().toList().sumOf { key: String ->
    val value: Any? = get(key)
    if (value == from) putString(key, to)
    if (value == from) 1 else value.renaming(from, to)
}
