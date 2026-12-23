package com.emm.mygame.feature.lessons

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.mygame.core.designsystem.control.GO_OUTLINED_PILL
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.control.OUTLINED_PILL
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.reviewsStepOf
import com.emm.mygame.feature.lessons.words.LessonVisit
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w360dp-h640dp")
class PathScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val screen: PathScreenFixture = PathScreenFixture(composeRule)

    private val workLesson: LessonId = LessonId("lesson-3")

    private val text: LearnerSnapshot.TextTitle =
        LearnerSnapshot.TextTitle(TextId("text-1"), "The Farm Road", fromLesson = firstLesson)

    private fun learnerAt(nextStep: LearnerNextStep): LearnerSnapshot = learnerOf(
        lessons = listOf(
            learnerLessonOf(firstLesson, isStudied = true, theme = "Greetings"),
            learnerLessonOf(secondLesson, theme = "At the market"),
            learnerLessonOf(workLesson, theme = "A busy week", topic = LearnerSnapshot.Topic.Work),
        ),
        texts = listOf(text),
        nextStep = nextStep,
    )

    private val studying: LearnerSnapshot = learnerAt(LearnerNextStep.LessonToStudy(secondLesson))

    private fun reviewing(readFirst: List<LessonId>): LearnerSnapshot =
        learnerAt(reviewsStepOf(count = 5, readFirst = readFirst, nextLesson = secondLesson))

    private fun inCard(line: String): SemanticsMatcher = hasText(line) and hasAnyAncestor(hasTestTag(PATH_CARD))

    private fun saysStep(label: String): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, label)

    @Test
    fun `the lesson to study is now, its card open on the one filled button`() {
        screen.show(studying)

        screen.node("At the market").assert(saysStep("Ahora"))
        screen.inList(hasTestTag(INK_PILL)).assert(hasText("Estudiar la lección 2")).performClick()

        assertEquals(listOf<LessonsIntent>(LessonsIntent.StudyTapped(secondLesson)), screen.intents)
    }

    @Test
    fun `a begun lesson goes on from its words`() {
        screen.show(reviewing(readFirst = listOf(firstLesson)))

        screen.inList(hasTestTag(INK_PILL)).assert(hasText("Seguir")).performClick()

        assertEquals(listOf<LessonVisit>(LessonVisit.Study(firstLesson)), screen.visits)
    }

    @Test
    fun `a studied lesson is studied again from its card`() {
        screen.show(studying)
        screen.openCard(PathNodeId.Lesson(firstLesson))

        screen.inList(inCard("Estudiar otra vez")).performClick()

        assertEquals(
            listOf<LessonVisit>(LessonVisit.Again(firstLesson, number = 1, theme = "Greetings")),
            screen.visits,
        )
        assertEquals(emptyList<LessonsIntent>(), screen.intents)
    }

    @Test
    fun `the reviews are now when every word was read, and their button starts them`() {
        screen.show(reviewing(readFirst = emptyList()))

        screen.node("Repasos pendientes: 5").assert(saysStep("Ahora"))
        screen.inList(hasTestTag(INK_PILL)).assert(hasText("Empezar los repasos")).performClick()

        assertEquals(listOf("reviews"), screen.opened)
    }

    @Test
    fun `the reviews' card leads to the unread words first`() {
        screen.show(reviewing(readFirst = listOf(firstLesson)))
        screen.openCard(PathNodeId.Reviews)

        screen.inList(inCard("Leer las palabras")).performClick()

        assertEquals(listOf<LessonVisit>(LessonVisit.Study(firstLesson)), screen.visits)
    }

    @Test
    fun `a learner who is caught up reads that no lesson is left and when the next review is`() {
        screen.show(
            learnerAt(LearnerNextStep.CaughtUp(text = text)).copy(nextDueAt = readInstant + 30.minutes),
        )

        screen.inList(hasText("No te queda ninguna lección por estudiar.")).assertIsDisplayed()
        screen.inList(hasText("Siguiente repaso: 30\u00a0min")).assertIsDisplayed()
    }

    @Test
    fun `a screen reader finds the caught-up card by its heading`() {
        screen.show(learnerAt(LearnerNextStep.CaughtUp(text = text)))

        screen.inList(hasText("No te queda ninguna lección por estudiar.")).assert(isHeading())
    }

    @Test
    fun `a screen reader finds a lesson's card by its heading`() {
        screen.show(studying)

        screen.inList(inCard("Lección 2")).assert(isHeading())
    }

    @Test
    fun `the newest text is one tap away for a learner who is caught up`() {
        screen.show(learnerAt(LearnerNextStep.CaughtUp(text = text)))

        screen.inList(hasTestTag(OUTLINED_PILL) and hasText("The Farm Road")).performClick()

        assertEquals(listOf("text-1"), screen.opened)
    }

    @Test
    fun `a studied lesson says so and its one button, in view, is not the step now`() {
        screen.show(studying)
        screen.openCard(PathNodeId.Lesson(firstLesson))

        screen.node("Greetings").assert(saysStep("Estudiada"))
        screen.inList(inCard("Lección 1")).assertIsDisplayed()
        composeRule.onNode(hasTestTag(GO_OUTLINED_PILL) and hasText("Estudiar otra vez")).assertIsDisplayed()
        composeRule.onAllNodes(hasTestTag(INK_PILL)).assertCountEquals(0)
    }

    @Test
    fun `a lesson ahead of the next one is started from its card`() {
        screen.show(studying)
        screen.place(LearnerSnapshot.Topic.Work, PathNodeId.Lesson(workLesson))

        screen.node("A busy week").assert(saysStep("Sin estudiar"))
        screen.inList(hasTestTag(GO_OUTLINED_PILL) and hasText("Estudiar la lección 3")).performClick()

        assertEquals(listOf<LessonsIntent>(LessonsIntent.StudyTapped(workLesson)), screen.intents)
    }

    @Test
    fun `an open text says no state, and its card opens it`() {
        screen.show(studying)
        screen.openCard(PathNodeId.Text(text.id))

        screen.node("The Farm Road").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
        screen.inList(inCard("Leer")).performClick()

        assertEquals(listOf("text-1"), screen.opened)
    }

    @Test
    fun `a tap on a node asks for its card`() {
        screen.show(studying)

        screen.node("Greetings").performClick()

        assertEquals(listOf<LessonsIntent>(LessonsIntent.NodeTapped(PathNodeId.Lesson(firstLesson))), screen.intents)
    }

    @Test
    fun `only the node whose card is open offers to collapse`() {
        screen.show(studying)

        screen.node("At the market").assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse))
        screen.node("Greetings").assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand))
    }

    @Test
    fun `the open topic is chosen and says how many of its lessons are studied`() {
        screen.show(studying)

        composeRule.onNode(isSelectable() and hasText("Día a día")).assertIsSelected()
        composeRule.onNodeWithText("1 de 2 lecciones estudiadas").assertIsDisplayed()
    }

    @Test
    fun `a tap on the other topic asks for it`() {
        screen.show(studying)

        composeRule.onNode(isSelectable() and hasText("En el trabajo")).performClick()

        assertEquals(listOf<LessonsIntent>(LessonsIntent.TopicTapped(LearnerSnapshot.Topic.Work)), screen.intents)
    }

    @Test
    fun `with now on the other topic, one outlined button names the lesson and goes there`() {
        screen.show(studying)
        screen.place(LearnerSnapshot.Topic.Work, card = null)

        screen.inList(hasTestTag(OUTLINED_PILL)).assert(hasText("Ir a la lección 2")).performClick()

        assertEquals(listOf<LessonsIntent>(LessonsIntent.NowTapped), screen.intents)
    }

    @Test
    fun `with the reviews on the other topic, the button names them`() {
        screen.show(reviewing(readFirst = emptyList()))
        screen.place(LearnerSnapshot.Topic.Work, card = null)

        screen.inList(hasTestTag(OUTLINED_PILL)).assert(hasText("Ir a los repasos"))
    }

    @Test
    fun `with now on the open topic, no button goes there`() {
        screen.show(studying)

        composeRule.onAllNodesWithText("Ir a la lección 2").assertCountEquals(0)
    }

    @Test
    fun `the placement's offer is a row above the path while the server offers it`() {
        screen.show(studying) {
            MyGameText(text = "Placement offer", style = MyGameTypography.body, color = MyGameTheme.colors.ink)
        }

        val offerTop: Float = screen.inList(hasText("Placement offer")).fetchSemanticsNode().boundsInRoot.top
        val firstNodeTop: Float = composeRule.onNode(hasText("Greetings")).fetchSemanticsNode().boundsInRoot.top

        assertEquals(true, offerTop < firstNodeTop)
    }

    @Test
    fun `a long path opens on what is now with the topics in view`() {
        val lessons: List<LearnerSnapshot.Lesson> = (1..67).map { number: Int ->
            learnerLessonOf(LessonId("lesson-$number"), isStudied = number < 50, theme = "Theme $number")
        }
        screen.show(
            learnerOf(
                lessons = lessons,
                nextStep = LearnerNextStep.LessonToStudy(LessonId("lesson-50")),
            ),
        )

        composeRule.onNode(hasText("Theme 50")).assertIsDisplayed()
        composeRule.onNode(hasTestTag(INK_PILL)).assertIsDisplayed()
        composeRule.onNode(isSelectable() and hasText("Día a día")).assertIsDisplayed()
    }

    private fun longPath(now: Int): LearnerSnapshot = learnerOf(
        lessons = (1..67).map { number: Int ->
            learnerLessonOf(LessonId("lesson-$number"), isStudied = number < 3, theme = "Theme $number")
        } + learnerLessonOf(LessonId("lesson-68"), theme = "A busy week", topic = LearnerSnapshot.Topic.Work),
        nextStep = LearnerNextStep.LessonToStudy(LessonId("lesson-$now")),
    )

    private fun lastNodeInView(): String {
        val bottom: Float = composeRule.onNode(hasTestTag(PATH_LIST)).fetchSemanticsNode().boundsInRoot.bottom
        return (1..67).map { number: Int -> "Theme $number" }.last { title: String ->
            composeRule.onAllNodes(hasText(title)).fetchSemanticsNodes().any { node: SemanticsNode ->
                node.boundsInRoot.height > 0 && node.positionInRoot.y + node.size.height <= bottom
            }
        }
    }

    @Test
    fun `a tap on the last node in view brings its whole card into view`() {
        screen.show(longPath(now = 68))
        screen.place(LearnerSnapshot.Topic.DayToDay, card = null)
        val tapped: String = lastNodeInView()

        composeRule.onNodeWithText(tapped).performClick()

        val list: Rect = composeRule.onNode(hasTestTag(PATH_LIST)).fetchSemanticsNode().boundsInRoot
        val card: SemanticsNode = composeRule.onNode(hasTestTag(PATH_CARD)).fetchSemanticsNode()
        assertEquals(true, card.positionInRoot.y + card.size.height <= list.bottom)
        composeRule.onNode(hasTestTag(GO_OUTLINED_PILL)).assertIsDisplayed()
        composeRule.onNodeWithText(tapped).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "+w640dp-h360dp-land")
    fun `in a short window a new learner finds the placement's offer above the first lesson`() {
        screen.show(learnerOf(lessons = listOf(learnerLessonOf(firstLesson, theme = "Greetings")))) {
            MyGameText(text = "Placement offer", style = MyGameTypography.body, color = MyGameTheme.colors.ink)
        }

        composeRule.onNodeWithText("Inicio").assertIsDisplayed()
        composeRule.onNodeWithText("Placement offer").assertIsDisplayed()
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `at font scale 2 the path opens on what is now when it is the first lesson at work`() {
        val workLessons: List<LearnerSnapshot.Lesson> = (2..9).map { number: Int ->
            learnerLessonOf(
                LessonId("lesson-$number"),
                theme = "Theme $number",
                topic = LearnerSnapshot.Topic.Work,
            )
        }
        screen.show(
            learnerOf(
                lessons = listOf(learnerLessonOf(firstLesson, isStudied = true)) + workLessons,
                nextStep = LearnerNextStep.LessonToStudy(secondLesson),
            ),
        )

        composeRule.onNode(hasText("Theme 2")).assertIsDisplayed()
        composeRule.onNodeWithText("Inicio").assertIsNotDisplayed()
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `at font scale 2 the path opens on what is now, under the two topics alone`() {
        screen.show(studying)

        composeRule.onNode(hasText("At the market")).assertIsDisplayed()
        composeRule.onNode(isSelectable() and hasText("En el trabajo")).assertIsDisplayed()
        composeRule.onNodeWithText("Inicio").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "+w640dp-h360dp-land")
    fun `on a phone turned to its side the path opens on what is now, under the two topics alone`() {
        screen.show(studying)

        composeRule.onNode(hasText("At the market")).assertIsDisplayed()
        composeRule.onNode(isSelectable() and hasText("En el trabajo")).assertIsDisplayed()
        composeRule.onNodeWithText("Inicio").assertDoesNotExist()
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `at font scale 2 the title and the count scroll above the path`() {
        screen.show(studying)

        screen.inList(hasText("Inicio")).assertIsDisplayed()
        screen.inList(hasText("1 de 2 lecciones estudiadas")).assertExists()
    }

    @Test
    fun `the learner sees the node before the one that is now`() {
        screen.show(studying)

        composeRule.onNode(hasText("The Farm Road")).assertIsDisplayed()
    }

    @Test
    fun `no node holds a state its shape does not tell`() {
        screen.show(studying)

        val states: List<String?> = listOf("Greetings", "The Farm Road", "At the market").map { title: String ->
            screen.node(title).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
        }

        assertEquals(listOf("Estudiada", null, "Ahora"), states)
    }
}
