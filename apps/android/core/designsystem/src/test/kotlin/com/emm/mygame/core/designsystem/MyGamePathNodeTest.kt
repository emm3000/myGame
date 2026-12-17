package com.emm.mygame.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.mygame.core.designsystem.navigation.MyGamePathMark
import com.emm.mygame.core.designsystem.navigation.MyGamePathNode
import com.emm.mygame.core.designsystem.navigation.MyGamePathStep
import com.emm.mygame.core.designsystem.navigation.MyGamePathTurn
import com.emm.mygame.core.designsystem.navigation.PATH_CHECK
import com.emm.mygame.core.designsystem.navigation.PATH_RING
import com.emm.mygame.core.designsystem.navigation.pathTurnOf
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val phoneContent: Dp = 320.dp

@RunWith(RobolectricTestRunner::class)
class MyGamePathNodeTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var clickCount: Int = 0

    private val node: SemanticsNodeInteraction
        get() = composeRule.onNode(hasClickAction())

    private fun show(
        step: MyGamePathStep,
        isOpen: Boolean = false,
        turn: MyGamePathTurn = MyGamePathTurn.Start,
        stepLabel: String? = "Now",
    ) {
        composeRule.setContent {
            MyGameTheme {
                Box(modifier = Modifier.width(phoneContent)) {
                    MyGamePathNode(
                        title = MyGameLabel(text = "A busy week", translation = null),
                        mark = MyGamePathMark.Number(number = 68, spoken = "Lesson 68"),
                        step = step,
                        turn = turn,
                        isOpen = isOpen,
                        onClick = { clickCount += 1 },
                        stepLabel = stepLabel,
                    )
                }
            }
        }
    }

    private fun shapesDrawn(): List<String> = listOf(PATH_CHECK, PATH_RING).filter { shape: String ->
        composeRule.onAllNodes(hasTestTag(shape), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun `a node that is done has a check`() {
        show(MyGamePathStep.Done)

        assertEquals(listOf(PATH_CHECK), shapesDrawn())
    }

    @Test
    fun `the node that is now has a ring`() {
        show(MyGamePathStep.Now)

        assertEquals(listOf(PATH_RING), shapesDrawn())
    }

    @Test
    fun `a node ahead has its title on a control with neither shape`() {
        show(MyGamePathStep.Ahead)

        node.assert(hasText("A busy week"))
        assertEquals(emptyList<String>(), shapesDrawn())
    }

    @Test
    fun `a screen reader hears where the node stands`() {
        show(MyGamePathStep.Now, stepLabel = "Now")

        node.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Now"))
    }

    @Test
    fun `a screen reader hears the number a check stands in for`() {
        show(MyGamePathStep.Done)

        node.assert(hasText("Lesson 68"))
    }

    @Test
    fun `a closed node offers to expand`() {
        show(MyGamePathStep.Ahead, isOpen = false)

        node.performSemanticsAction(SemanticsActions.Expand)

        assertEquals(1, clickCount)
    }

    @Test
    fun `an open node offers to collapse`() {
        show(MyGamePathStep.Ahead, isOpen = true)

        node.performSemanticsAction(SemanticsActions.Collapse)

        assertEquals(1, clickCount)
    }

    @Test
    fun `a tap on the node is a button's`() {
        show(MyGamePathStep.Ahead)

        node.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertHeightIsAtLeast(MyGameSizes.control)
            .performClick()

        assertEquals(1, clickCount)
    }

    @Test
    fun `a turn moves the node across the room beside it`() {
        show(MyGamePathStep.Ahead, turn = MyGamePathTurn.End)

        val bounds: DpRect = node.getBoundsInRoot()

        assertTrue("starts at ${bounds.left}", bounds.left > 0.dp)
        assertEquals(phoneContent.value, bounds.right.value, 1f)
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `large type takes the whole width at every turn`() {
        show(MyGamePathStep.Ahead, turn = MyGamePathTurn.End)

        val bounds: DpRect = node.getBoundsInRoot()

        assertEquals(0.dp to phoneContent, bounds.left to bounds.right)
    }

    @Test
    fun `the turns go out and come back`() {
        val turns: List<MyGamePathTurn> = List(size = 5, init = ::pathTurnOf)

        assertEquals(
            listOf(
                MyGamePathTurn.Start,
                MyGamePathTurn.Middle,
                MyGamePathTurn.End,
                MyGamePathTurn.Middle,
                MyGamePathTurn.Start,
            ),
            turns,
        )
    }
}
