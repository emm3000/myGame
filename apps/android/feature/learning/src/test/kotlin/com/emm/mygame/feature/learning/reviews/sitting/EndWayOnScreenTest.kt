package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.toSize
import com.emm.mygame.core.designsystem.control.GO_OUTLINED_PILL
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.control.OUTLINED_PILL
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.learning.reviews.CUT_LINE
import com.emm.mygame.feature.learning.reviews.DealtReviews
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewNavigation
import com.emm.mygame.feature.learning.reviews.ReviewScreen
import com.emm.mygame.feature.learning.reviews.ReviewServerView
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.firstReadAt
import com.emm.mygame.feature.learning.reviews.wayOn
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class EndWayOnScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val ways: MutableList<String> = mutableListOf()

    private val sent: MutableList<ReviewIntent> = mutableListOf()

    private val navigation: ReviewNavigation = ReviewNavigation(
        onPracticeOpen = { words: List<WordId> -> ways += "practice of ${words.map(WordId::value)}" },
        onLessonOpen = { lesson: LessonId -> ways += "words of ${lesson.value}" },
        onReviewsOpen = { ways += "reviews" },
        onTalkOpen = { ways += "talk" },
        onHomeOpen = { ways += "home" },
        onClose = { ways += "close" },
    )

    private val missed: List<WordId> = listOf(WordId("lesson-1-1"), WordId("lesson-2-1"))

    private val goHomeBelow: SemanticsMatcher = hasTestTag(OUTLINED_PILL) and hasText("Ir a Inicio")

    private val outlinedStudy: SemanticsMatcher = hasTestTag(GO_OUTLINED_PILL) and hasText("Estudiar la lección 12")

    private val outlinedGoHome: SemanticsMatcher = hasTestTag(GO_OUTLINED_PILL) and hasText("Ir a Inicio")

    private val studyTwelve: ReviewUiState.EndWayOn.StudyLesson = ReviewUiState.EndWayOn.StudyLesson(
        lesson = LessonId("lesson-12"),
        number = 12,
        start = ReviewUiState.LessonStart.Idle,
    )

    private fun draw(
        wayOn: ReviewUiState.EndWayOn,
        dealt: DealtReviews = DealtReviews.AllDue,
        isReviewDue: Boolean = false,
        language: CopyLanguage? = null,
    ): MutableState<ReviewUiState.NothingDue> = draw(
        opening = ReviewUiState.NothingDue(
            dueAt = firstReadAt + 9.minutes,
            isReviewDue = isReviewDue,
            sitting = null,
            wayOn = wayOn,
            isTalkOffered = false,
        ),
        dealt = dealt,
        language = language,
    )

    private fun draw(
        opening: ReviewUiState.NothingDue,
        dealt: DealtReviews = DealtReviews.AllDue,
        language: CopyLanguage? = null,
    ): MutableState<ReviewUiState.NothingDue> {
        val end: MutableState<ReviewUiState.NothingDue> = mutableStateOf(opening)
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme {
                    ReviewScreen(state = end.value, onIntent = sent::add, navigation = navigation, dealt = dealt)
                }
            }
        }
        return end
    }

    private fun comeDue(end: MutableState<ReviewUiState.NothingDue>) {
        composeRule.runOnIdle { end.value = end.value.copy(isReviewDue = true) }
        composeRule.waitForIdle()
    }

    private fun boundsOf(button: SemanticsMatcher): Rect {
        val drawn: SemanticsNode = composeRule.onNode(button).fetchSemanticsNode()
        return Rect(offset = drawn.positionInRoot, size = drawn.size.toSize())
    }

    @Test
    fun `the filled button opens the practice of the missed words`() {
        draw(ReviewUiState.EndWayOn.Practice(missed))

        composeRule.onNode(wayOn("Practicar estas palabras")).performScrollTo().performClick()

        assertEquals(listOf("practice of [lesson-1-1, lesson-2-1]"), ways)
    }

    @Test
    fun `Go home is a second button beside another way on`() {
        draw(ReviewUiState.EndWayOn.Practice(missed))

        composeRule.onNode(goHomeBelow).performScrollTo().performClick()

        assertEquals(listOf("home"), ways)
    }

    @Test
    fun `Go home is the one filled button when nothing else leads on`() {
        draw(ReviewUiState.EndWayOn.Home)

        composeRule.onNode(wayOn("Ir a Inicio")).assertExists()
        composeRule.onAllNodesWithTag(OUTLINED_PILL).assertCountEquals(0)
    }

    @Test
    fun `while the way on is read, Go home is already there and no filled button is`() {
        draw(ReviewUiState.EndWayOn.Reading)

        composeRule.onNode(goHomeBelow).assertExists()
        composeRule.onAllNodesWithTag(INK_PILL).assertCountEquals(0)
    }

    @Test
    fun `the filled button studies the next lesson by its number`() {
        draw(studyTwelve)

        composeRule.onNode(wayOn("Estudiar la lección 12")).performScrollTo().performClick()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.StudyTapped), sent)
    }

    @Test
    fun `the next lesson is named in English for a learner with no help language`() {
        draw(studyTwelve, language = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English))

        composeRule.onNode(wayOn("Study lesson 12")).assertExists()
    }

    @Test
    fun `a lesson on its way is a busy button that takes no second tap`() {
        draw(studyTwelve.copy(start = ReviewUiState.LessonStart.Waiting))

        composeRule.onNode(wayOn("Estudiar la lección 12")).assertIsNotEnabled()
    }

    @Test
    fun `a lesson the server did not find says so beside the button`() {
        draw(studyTwelve.copy(start = ReviewUiState.LessonStart.LessonNotFound))

        composeRule.onNodeWithText("Esa lección ya no está en tu lista.").assertExists()
    }

    @Test
    fun `a lesson already studied says so beside the button`() {
        draw(studyTwelve.copy(start = ReviewUiState.LessonStart.LessonAlreadyStudied))

        composeRule.onNodeWithText("Ya estudiaste esa lección: sus palabras están en tu repaso.").assertExists()
    }

    @Test
    fun `a lesson that could not be asked for says so beside the button`() {
        draw(studyTwelve.copy(start = ReviewUiState.LessonStart.Unreachable))

        composeRule.onNodeWithText(CUT_LINE).assertExists()
    }

    @Test
    fun `Go on opens the words of the lesson already begun`() {
        draw(ReviewUiState.EndWayOn.GoOn(LessonId("lesson-12")))

        composeRule.onNode(wayOn("Seguir")).performScrollTo().performClick()

        assertEquals(listOf("words of lesson-12"), ways)
    }

    @Test
    fun `Start the reviews opens a new sitting in the place of the reviews that ended`() {
        draw(ReviewUiState.EndWayOn.StartReviews)

        composeRule.onNode(wayOn("Empezar los repasos")).performScrollTo().performClick()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.StartTapped), sent)
    }

    @Test
    fun `Start the reviews leaves a lesson's third part for the reviews`() {
        draw(ReviewUiState.EndWayOn.StartReviews, dealt = DealtReviews.OfLesson(LessonId("lesson-1")))

        composeRule.onNode(wayOn("Empezar los repasos")).performScrollTo().performClick()

        assertEquals(listOf("reviews"), ways)
    }

    @Test
    fun `a word that comes due adds no second Start the reviews`() {
        draw(ReviewUiState.EndWayOn.StartReviews, isReviewDue = true)

        composeRule.onAllNodesWithTag(GO_OUTLINED_PILL).assertCountEquals(0)
    }

    @Test
    fun `a word that comes due outlines the lesson where it stands and draws Start the reviews filled under it`() {
        val end: MutableState<ReviewUiState.NothingDue> = draw(studyTwelve)
        val whileNoneIsDue: Rect = boundsOf(wayOn("Estudiar la lección 12"))

        comeDue(end)

        assertEquals(whileNoneIsDue, boundsOf(outlinedStudy))
        assertTrue(boundsOf(wayOn("Empezar los repasos")).top >= whileNoneIsDue.bottom)
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `the lesson does not move at font scale 2 when a word comes due`() {
        val end: MutableState<ReviewUiState.NothingDue> = draw(studyTwelve)
        val whileNoneIsDue: Rect = boundsOf(wayOn("Estudiar la lección 12"))

        comeDue(end)

        assertEquals(whileNoneIsDue, boundsOf(outlinedStudy))
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `the lesson named in English does not move at font scale 2 when a word comes due`() {
        val end: MutableState<ReviewUiState.NothingDue> =
            draw(studyTwelve, language = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English))
        val whileNoneIsDue: Rect = boundsOf(wayOn("Study lesson 12"))

        comeDue(end)

        val onceDue: Rect = boundsOf(hasTestTag(GO_OUTLINED_PILL) and hasText("Study lesson 12"))
        assertEquals(whileNoneIsDue, onceDue)
    }

    @Test
    fun `Go home does not move when a word comes due`() {
        val end: MutableState<ReviewUiState.NothingDue> = draw(studyTwelve)
        val whileNoneIsDue: Rect = boundsOf(goHomeBelow)

        comeDue(end)

        assertEquals(whileNoneIsDue, boundsOf(goHomeBelow))
    }

    @Test
    fun `a tap already begun on the lesson studies it when a word comes due under the finger`() {
        val end: MutableState<ReviewUiState.NothingDue> = draw(studyTwelve)
        composeRule.onNode(wayOn("Estudiar la lección 12")).performScrollTo().performTouchInput { down(center) }

        comeDue(end)
        composeRule.onNode(outlinedStudy).performTouchInput { up() }

        assertEquals(listOf<ReviewIntent>(ReviewIntent.StudyTapped), sent)
    }

    @Test
    fun `a lesson being started keeps its place and its waiting state when a word comes due`() {
        val end: MutableState<ReviewUiState.NothingDue> =
            draw(studyTwelve.copy(start = ReviewUiState.LessonStart.Waiting))
        val whileNoneIsDue: Rect = boundsOf(wayOn("Estudiar la lección 12"))

        comeDue(end)

        composeRule.onNode(outlinedStudy).assertIsNotEnabled()
        assertEquals(whileNoneIsDue, boundsOf(outlinedStudy))
    }

    @Test
    fun `the filled Start the reviews under the lesson opens a new sitting`() {
        draw(studyTwelve, isReviewDue = true)

        composeRule.onNode(wayOn("Empezar los repasos")).performScrollTo().performClick()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.StartTapped), sent)
    }

    @Test
    fun `with every lesson studied, a word that comes due fills Start the reviews and outlines Go home`() {
        val end: MutableState<ReviewUiState.NothingDue> = draw(ReviewUiState.EndWayOn.Home)
        val whileNoneIsDue: Rect = boundsOf(wayOn("Ir a Inicio"))

        comeDue(end)

        assertEquals(whileNoneIsDue, boundsOf(outlinedGoHome))
        assertTrue(boundsOf(wayOn("Empezar los repasos")).top >= whileNoneIsDue.bottom)
    }

    @Test
    fun `an end whose learner read failed fills Start the reviews once a word is due`() {
        val unread: ReviewServerView = ReviewServerView.none.learnerRead(LearnerReadResult.Unreachable)
        draw(unread.endAt(nextDueAt = firstReadAt, now = firstReadAt, isReviewDue = true))

        composeRule.onNode(wayOn("Empezar los repasos")).assertExists()
        composeRule.onNode(outlinedGoHome).assertExists()
    }

    @Test
    fun `Work on these words stays filled when a word comes due`() {
        comeDue(draw(ReviewUiState.EndWayOn.Practice(missed)))

        composeRule.onNode(wayOn("Practicar estas palabras")).assertExists()
        composeRule.onAllNodesWithTag(INK_PILL).assertCountEquals(1)
    }

    @Test
    fun `Go on stays filled when a word comes due`() {
        comeDue(draw(ReviewUiState.EndWayOn.GoOn(LessonId("lesson-12"))))

        composeRule.onNode(wayOn("Seguir")).assertExists()
        composeRule.onAllNodesWithTag(INK_PILL).assertCountEquals(1)
    }

    @Test
    fun `Go home under Work on these words does not move when a word comes due`() {
        val end: MutableState<ReviewUiState.NothingDue> = draw(ReviewUiState.EndWayOn.Practice(missed))
        val whileNoneIsDue: Rect = boundsOf(goHomeBelow)

        comeDue(end)

        assertEquals(whileNoneIsDue, boundsOf(goHomeBelow))
    }

    @Test
    fun `Go home under Go on does not move when a word comes due`() {
        val end: MutableState<ReviewUiState.NothingDue> = draw(ReviewUiState.EndWayOn.GoOn(LessonId("lesson-12")))
        val whileNoneIsDue: Rect = boundsOf(goHomeBelow)

        comeDue(end)

        assertEquals(whileNoneIsDue, boundsOf(goHomeBelow))
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `both buttons can be reached on a 360 by 640 window at font scale 2`() {
        draw(ReviewUiState.EndWayOn.Practice(missed))

        composeRule.onNode(wayOn("Practicar estas palabras")).performScrollTo().assertIsDisplayed()
        composeRule.onNode(goHomeBelow).performScrollTo().assertIsDisplayed()
    }
}
