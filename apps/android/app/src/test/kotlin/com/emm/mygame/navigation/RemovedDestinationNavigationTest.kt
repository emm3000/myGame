package com.emm.mygame.navigation

import android.os.Bundle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import com.emm.mygame.FakeAppGraph
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SignedInPlayer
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
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val sessions: FakeSessionRepository = FakeSessionRepository()

    private val app: FakeAppGraph = FakeAppGraph(fakePortBindings(sessions = sessions))

    private var registry: SaveableStateRegistry? by mutableStateOf(registryOver(emptyMap()))

    private val session: RestoreResult =
        RestoreResult.SignedIn(
            SignedInPlayer("ines@example.com", isEmailVerified = true, scaffold = PlayerScaffold.Spanish),
        )

    private val todayLoading: SemanticsMatcher = hasContentDescription("Estamos leyendo tus lecciones…")

    private val learnTitle: SemanticsMatcher = isHeading() and hasText("Aprender")

    private val learnTab: SemanticsMatcher =
        hasContentDescription("Aprender") and hasAnyAncestor(hasTestTag(NAVIGATION_BAR)) and hasClickAction()

    @Test
    fun `opens Today, still signed in, over a back stack saved on the Town tab`() {
        restoringLearnAs("com.emm.mygame.Destination\$Town")

        waitFor(todayLoading)
        assertEquals(0, sessions.signOutCount)
    }

    @Test
    fun `opens Today, still signed in, over a back stack saved on a place's page`() {
        restoringLearnAs("com.emm.mygame.Destination\$Place")

        waitFor(todayLoading)
        assertEquals(0, sessions.signOutCount)
    }

    @Test
    fun `opens the saved screen over a back stack whose destinations all exist`() {
        restoringLearnAs(LESSONS)

        waitFor(learnTitle)
    }

    private fun restoringLearnAs(savedClassName: String) {
        sessions.answerRestore(session)
        showTheApp()
        waitFor(learnTab)
        composeRule.onNode(learnTab).performClick()
        waitFor(learnTitle)

        val saved: Map<String, List<Any?>> = composeRule.runOnIdle { checkNotNull(registry).performSave() }
        assertEquals(1, saved.renaming(LESSONS, savedClassName))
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
                            AppNavigation(reminderTaps = emptyFlow(), mailedLinks = emptyFlow())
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
        const val LESSONS: String = "com.emm.mygame.Destination\$Lessons"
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
