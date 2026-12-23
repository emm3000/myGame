package com.emm.mygame.feature.lessons

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
class PathOpeningTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val screen: PathScreenFixture = PathScreenFixture(composeRule)

    private val offer: @Composable () -> Unit = {
        MyGameText(text = "Placement offer", style = MyGameTypography.body, color = MyGameTheme.colors.ink)
    }

    private fun pathAt(now: Int): LearnerSnapshot = learnerOf(
        lessons = (1..20).map { number: Int ->
            learnerLessonOf(LessonId("lesson-$number"), isStudied = number < now, theme = "Theme $number")
        },
        nextStep = LearnerNextStep.LessonToStudy(LessonId("lesson-$now")),
    )

    @Test
    fun `with no offer drawn, Home opens on now when it is the first lesson`() {
        screen.show(pathAt(now = 1))

        composeRule.onNode(hasText("Theme 1")).assertIsDisplayed()
        composeRule.onNode(hasText("Inicio")).assertIsNotDisplayed()
    }

    @Test
    fun `while the offer is drawn, Home opens on the placement's row, whichever lesson is now`() {
        screen.show(pathAt(now = 5), placement = offer)

        composeRule.onNode(hasText("Placement offer")).assertIsDisplayed()
    }

    @Test
    fun `an offer that arrives once Home is open brings its row into view`() {
        screen.show(pathAt(now = 1))

        screen.offer(offer)

        composeRule.onNode(hasText("Placement offer")).assertIsDisplayed()
    }

    @Test
    fun `an offer that ends while Home shows it leaves Home on now`() {
        screen.show(pathAt(now = 5), placement = offer)

        screen.offer(null)

        composeRule.onNode(hasText("Theme 5")).assertIsDisplayed()
    }

    @Test
    fun `an offer that arrives after the learner scrolled the path leaves it where it is`() {
        screen.show(pathAt(now = 1))
        screen.node("Theme 12").assertIsDisplayed()

        screen.offer(offer)

        composeRule.onNode(hasText("Theme 12")).assertIsDisplayed()
    }
}
