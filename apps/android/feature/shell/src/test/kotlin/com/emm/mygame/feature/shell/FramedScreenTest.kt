package com.emm.mygame.feature.shell

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.graphics.Insets
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.feature.shell.bar.Tab
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class FramedScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a tab's root starts at the top of its frame, with no header over it`() {
        showFrame(kind = FrameKind.Home) { Content() }

        composeRule.onNodeWithText(CONTENT).assertTopPositionInRootIsEqualTo(0.dp)
    }

    @Test
    fun `the frame of a tab's root leaves the status bar to its screen`() {
        showFrame(kind = FrameKind.Home) {
            Box(modifier = Modifier.statusBarsPadding()) { Content() }
        }

        drawStatusBarOf(pixels = STATUS_BAR_PIXELS)

        composeRule.onNodeWithText(CONTENT)
            .assertTopPositionInRootIsEqualTo(with(composeRule.density) { STATUS_BAR_PIXELS.toDp() })
    }

    @Test
    fun `TalkBack reads the header before a content that asks for an early turn`() {
        turnTalkBackOn()
        showFrame(kind = FrameKind.Door) {
            Content(modifier = Modifier.semantics { traversalIndex = -1f })
        }

        val header: SemanticsNode = composeRule.onNode(hasText("Yo") and hasClickAction()).fetchSemanticsNode()
        val content: SemanticsNode = composeRule.onNodeWithText(CONTENT).fetchSemanticsNode()

        assertEquals(content.id, header.readBefore())
    }

    private fun showFrame(kind: FrameKind, content: @Composable () -> Unit) {
        composeRule.setContent {
            MyGameTheme {
                FramedScreen(
                    kind = kind,
                    navigation = ShellNavigation(
                        tabUnder = Tab.Me,
                        isOnTabRoot = kind == FrameKind.Home,
                        areLinksEnabled = true,
                        onTabOpen = {},
                    ),
                    content = content,
                )
            }
        }
    }

    @Composable
    private fun Content(modifier: Modifier = Modifier) {
        MyGameText(
            text = CONTENT,
            style = MyGameTypography.body,
            color = MyGameTheme.colors.ink,
            modifier = modifier,
        )
    }

    private fun turnTalkBackOn() {
        val manager: AccessibilityManager =
            RuntimeEnvironment.getApplication().getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        shadowOf(manager).setEnabledAccessibilityServiceList(listOf(AccessibilityServiceInfo()))
        shadowOf(manager).setTouchExplorationEnabled(true)
        shadowOf(manager).setEnabled(true)
    }

    private fun SemanticsNode.readBefore(): Int = composeRule.runOnIdle {
        val provider: AccessibilityNodeProvider = view().accessibilityNodeProvider
        val info: AccessibilityNodeInfo = checkNotNull(provider.createAccessibilityNodeInfo(id))
        provider.addExtraDataToAccessibilityNodeInfo(id, info, TRAVERSAL_BEFORE, Bundle.EMPTY)
        info.extras.getInt(TRAVERSAL_BEFORE, NO_NODE)
    }

    private fun drawStatusBarOf(pixels: Int) {
        val insets: WindowInsets = WindowInsets.Builder()
            .setInsets(WindowInsets.Type.statusBars(), Insets.of(0, pixels, 0, 0))
            .build()
        val shown: SemanticsNode = composeRule.onNodeWithText(CONTENT).fetchSemanticsNode()
        composeRule.runOnIdle { shown.view().dispatchApplyWindowInsets(insets) }
    }

    private fun SemanticsNode.view(): View = (root as ViewRootForTest).view

    private companion object {
        const val CONTENT: String = "I drink water."
        const val STATUS_BAR_PIXELS: Int = 24
        const val NO_NODE: Int = -1
        const val TRAVERSAL_BEFORE: String = "android.view.accessibility.extra.EXTRA_DATA_TEST_TRAVERSALBEFORE_VAL"
    }
}
