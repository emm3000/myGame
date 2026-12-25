package com.emm.mygame.core.designsystem

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.emm.mygame.core.designsystem.art.MyGameIcons
import com.emm.mygame.core.designsystem.navigation.MyGameNavigationBar
import com.emm.mygame.core.designsystem.navigation.MyGameNavigationCount
import com.emm.mygame.core.designsystem.navigation.MyGameNavigationItem
import com.emm.mygame.core.designsystem.navigation.MyGameNavigationItems
import com.emm.mygame.core.designsystem.navigation.navigationLabelTagOf
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val MEASURED_TOLERANCE: Float = 1f

private fun spanish(text: String): MyGameLabel = MyGameLabel(text = text, translation = null)

private val home: MyGameLabel = MyGameLabel(text = "Home", translation = "Inicio")

private val review: MyGameLabel = MyGameLabel(text = "Review", translation = "Repaso")

private val me: MyGameLabel = MyGameLabel(text = "Me", translation = "Yo")

private val scaffolded: List<MyGameLabel> = listOf(home, review, me)

private val threeDue: MyGameNavigationCount =
    MyGameNavigationCount(drawn = "3", label = MyGameLabel(text = "Reviews due: 3", translation = null))

@RunWith(RobolectricTestRunner::class)
class MyGameNavigationBarTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a tab with a count in one language says its label, then what the count counts`() {
        setReviewTab(label = spanish("Repaso"), due = spanish("Repasos pendientes: 5"))

        assertEquals(listOf(AnnotatedString("Repaso, Repasos pendientes: 5")), saidByTheTab())
    }

    @Test
    fun `a tab with a count says all its English, then all its scaffold line, each in its language`() {
        setReviewTab(
            label = MyGameLabel(text = "Review", translation = "Repaso", translationLanguageTag = "es"),
            due = MyGameLabel(
                text = "Reviews due: 5",
                translation = "Repasos pendientes: 5",
                translationLanguageTag = "es",
            ),
        )

        val said: AnnotatedString = saidByTheTab().single()
        assertEquals("Review, Reviews due: 5\nRepaso, Repasos pendientes: 5", said.text)
        assertEquals(
            listOf(
                "Review, Reviews due: 5" to LocaleList("en"),
                "Repaso, Repasos pendientes: 5" to LocaleList("es"),
            ),
            said.spanStyles.map { span: AnnotatedString.Range<SpanStyle> ->
                said.text.substring(span.start, span.end).trim() to span.item.localeList
            },
        )
    }

    @Test
    fun `a tab carries no content description, which could name no language`() {
        setScaffoldedBar()

        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
            .assertCountEquals(0)
    }

    private fun setReviewTab(label: MyGameLabel, due: MyGameLabel) {
        composeRule.setContent {
            MyGameTheme {
                MyGameNavigationBar(
                    items = MyGameNavigationItems(
                        listOf(
                            MyGameNavigationItem(
                                label = label,
                                icon = MyGameIcons.review,
                                isOpen = false,
                                onClick = {},
                                count = MyGameNavigationCount(drawn = "5", label = due),
                            ),
                        ),
                    ),
                )
            }
        }
    }

    private fun saidByTheTab(): List<AnnotatedString> =
        composeRule.onNode(hasClickAction()).fetchSemanticsNode()
            .config.getOrElse(SemanticsProperties.Text) { emptyList() }

    @Test
    @Config(qualifiers = "+w240dp-h640dp", fontScale = 2.0f)
    fun `a label too wide for its tab at the largest font keeps one line`() {
        composeRule.setContent {
            MyGameTheme {
                MyGameNavigationBar(
                    items = MyGameNavigationItems(
                        listOf(
                            MyGameNavigationItem(spanish("Inicio"), MyGameIcons.home, isOpen = true, onClick = {}),
                            MyGameNavigationItem(spanish("Repaso"), MyGameIcons.review, isOpen = false, onClick = {}),
                            MyGameNavigationItem(spanish("Yo"), MyGameIcons.me, isOpen = false, onClick = {}),
                        ),
                    ),
                )
            }
        }

        val oneLineTab: Float = composeRule.onNodeWithText("Yo").getBoundsInRoot().height.value
        val widestTab: Float = composeRule.onNodeWithText("Repaso").getBoundsInRoot().height.value

        assertTrue("$widestTab dp against $oneLineTab dp", widestTab <= oneLineTab + MEASURED_TOLERANCE)
    }

    @Test
    @Config(qualifiers = "es-w240dp-h640dp", fontScale = 2.0f)
    fun `at the largest font in Spanish the three labels keep one size and a gap between neighbours`() {
        setScaffoldedBar()

        val labels: List<DpRect> = scaffolded.map { label: MyGameLabel ->
            composeRule.onNodeWithTag(navigationLabelTagOf(label), useUnmergedTree = true).getBoundsInRoot()
        }
        val heights: Set<Float> = labels.map { label: DpRect -> label.height.value }.toSet()
        assertEquals("one height for three labels of two lines", 1, heights.size)
        labels.zipWithNext { left: DpRect, right: DpRect ->
            val gap: Float = right.left.value - left.right.value
            assertTrue("$gap dp between $left and $right", gap >= MyGameSpacing.step2.value - MEASURED_TOLERANCE)
        }
    }

    @Test
    @Config(qualifiers = "es-w360dp-h640dp")
    fun `at the default font the three tabs share the bar equally`() {
        setScaffoldedBar()

        val widths: List<Float> = scaffolded.map { label: MyGameLabel -> tabBoundsOf(label).width.value }

        assertEquals(listOf(120f, 120f, 120f), widths)
    }

    @Test
    @Config(qualifiers = "es-w200dp-h640dp", fontScale = 2.0f)
    fun `at the largest font on a bar too narrow for every label each tab keeps a touch target`() {
        setScaffoldedBar()

        scaffolded.forEach { label: MyGameLabel ->
            val width: Float = tabBoundsOf(label).width.value
            assertTrue("${label.text} is $width dp", width >= MyGameSizes.control.value - MEASURED_TOLERANCE)
        }
    }

    private fun setScaffoldedBar() {
        composeRule.setContent {
            MyGameTheme {
                MyGameNavigationBar(
                    items = MyGameNavigationItems(
                        listOf(
                            MyGameNavigationItem(home, MyGameIcons.home, isOpen = false, onClick = {}),
                            MyGameNavigationItem(
                                label = review,
                                icon = MyGameIcons.review,
                                isOpen = true,
                                onClick = {},
                                count = threeDue,
                            ),
                            MyGameNavigationItem(me, MyGameIcons.me, isOpen = false, onClick = {}),
                        ),
                    ),
                )
            }
        }
    }

    private fun tabBoundsOf(label: MyGameLabel): DpRect =
        composeRule.onNodeWithText(label.text, substring = true).getBoundsInRoot()
}
