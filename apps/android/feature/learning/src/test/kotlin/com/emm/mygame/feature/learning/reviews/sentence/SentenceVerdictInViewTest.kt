package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.feature.learning.reviews.ReviewScreen
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.assertWhollyInView
import com.emm.mygame.feature.learning.reviews.nowhere
import com.emm.mygame.feature.learning.reviews.wayOn
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
class SentenceVerdictInViewTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val written: ReviewUiState.Reviewing =
        recallingSentence(stage = ReviewUiState.SentenceStage.Writing, typed = LONG_FRAME)

    @Test
    fun `the frame drawn above a same sentence leaves its verdict in view at the largest font scale`() {
        rateAsSame()

        composeRule.assertWhollyInView("Correcto.")
    }

    @Test
    fun `the verdict is revealed together with its button`() {
        rateAsSame()

        composeRule.assertWhollyInView("Siguiente")
    }

    private fun rateAsSame() {
        val shown: MutableState<ReviewUiState> = mutableStateOf(written)
        composeRule.setContent {
            MyGameTheme { ReviewScreen(state = shown.value, onIntent = {}, navigation = nowhere) }
        }
        composeRule.onNode(wayOn("Comprobar")).performScrollTo()

        composeRule.runOnIdle {
            shown.value =
                written.copy(step = ReviewUiState.ReviewStep.Correct(retainedLesson = null, frame = LONG_FRAME))
        }
        composeRule.waitForIdle()
    }

    private companion object {
        const val LONG_FRAME: String = "Let's put up the schedule in the office, where everybody can see it."
    }
}
