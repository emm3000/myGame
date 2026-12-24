package com.emm.mygame

import android.os.Looper
import android.os.SystemClock
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.emm.mygame.core.designsystem.control.RECORDING_TIME_LEFT
import com.emm.mygame.core.designsystem.control.RECORDING_TIME_LEFT_TEXT
import com.emm.mygame.core.testing.FakePhoneRecorder
import java.util.concurrent.TimeUnit
import kotlin.time.Clock
import kotlin.time.Instant
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController

@RunWith(RobolectricTestRunner::class)
class TalkRotationTest {

    @get:Rule
    val composeRule: ComposeTestRule = createEmptyComposeRule()

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private val stop: SemanticsMatcher = hasText("Detener", substring = true) and hasClickAction()

    @Before
    fun openATalk() {
        RebuildHostActivity.shown = RebuildHostActivity.Shown(
            app = FakeAppGraph(fakePortBindings(clock = LooperClock, recorder = recorder)),
            destinations = listOf(Destination.Home, Destination.ReviewTab, Destination.Talk),
        )
    }

    @After
    fun forgetTheHostContent() {
        RebuildHostActivity.shown = null
    }

    private fun recording(): ActivityController<RebuildHostActivity> {
        val host: ActivityController<RebuildHostActivity> =
            Robolectric.buildActivity(RebuildHostActivity::class.java).setup()
        waitFor(hasText("Grabar"))
        composeRule.onNode(hasText("Grabar") and hasClickAction()).performClick()
        waitFor(stop)
        return host
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        composeRule.waitUntil(WAIT_MILLIS) { composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun timeLeft(): String = composeRule
        .onNodeWithTag(RECORDING_TIME_LEFT, useUnmergedTree = true)
        .fetchSemanticsNode()
        .config[RECORDING_TIME_LEFT_TEXT]

    private fun assertTheSameTakeGoesOn() {
        waitFor(stop)
        assertEquals(true to 1, recorder.isRecording to recorder.takeCount)
    }

    @Test
    fun `a rotation during a take leaves it running`() {
        val host: ActivityController<RebuildHostActivity> = recording()

        RuntimeEnvironment.setQualifiers("+land")
        composeRule.runOnIdle { host.recreate() }

        assertTheSameTakeGoesOn()
    }

    @Test
    fun `the time left goes on dropping after a rotation`() {
        val host: ActivityController<RebuildHostActivity> = recording()
        composeRule.runOnIdle { host.recreate() }
        waitFor(stop)

        shadowOf(Looper.getMainLooper()).idleFor(COUNTED_SECONDS, TimeUnit.SECONDS)
        val leftAtFirst: String = timeLeft()
        shadowOf(Looper.getMainLooper()).idleFor(COUNTED_SECONDS, TimeUnit.SECONDS)

        assertEquals("0:57" to "0:54", leftAtFirst to timeLeft())
    }

    @Test
    fun `leaving the app right after a rotation cuts the take`() {
        val host: ActivityController<RebuildHostActivity> = recording()

        composeRule.runOnIdle { host.recreate().pause().stop() }
        shadowOf(Looper.getMainLooper()).idleFor(COUNTED_SECONDS, TimeUnit.SECONDS)

        assertFalse("the take goes on out of sight", recorder.isRecording)
    }

    @Test
    fun `a theme change during a take leaves it running`() {
        val host: ActivityController<RebuildHostActivity> = recording()

        RuntimeEnvironment.setQualifiers("+night")
        composeRule.runOnIdle { host.recreate() }

        assertTheSameTakeGoesOn()
    }

    @Test
    fun `a font size change during a take leaves it running`() {
        val host: ActivityController<RebuildHostActivity> = recording()

        RuntimeEnvironment.setFontScale(LARGEST_TYPE)
        composeRule.runOnIdle { host.recreate() }

        assertTheSameTakeGoesOn()
    }

    @Test
    fun `leaving the app after a rotation cuts the take`() {
        val host: ActivityController<RebuildHostActivity> = recording()
        composeRule.runOnIdle { host.recreate() }
        waitFor(stop)

        composeRule.runOnIdle { host.pause().stop() }

        assertFalse("the take goes on out of sight", recorder.isRecording)
    }

    private companion object {
        const val WAIT_MILLIS: Long = 5_000
        const val LARGEST_TYPE: Float = 2f
        const val COUNTED_SECONDS: Long = 3
    }
}

private object LooperClock : Clock {

    override fun now(): Instant = Instant.fromEpochMilliseconds(SystemClock.uptimeMillis())
}
