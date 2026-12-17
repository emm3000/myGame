package com.emm.mygame.feature.lessons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.overview.PathCounts
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LessonsCardGroundTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var sunken: Color = Color.Unspecified

    private val laterLesson: LessonsUiState.LessonCard = LessonsUiState.LessonCard(
        lesson = secondLesson,
        number = 2,
        theme = "Work and money",
        wordCount = 5,
        path = PathCounts(held = 0, read = 0, reviewed = 0, learned = 0),
        isStudied = false,
    )

    private val laterLessons: LessonsUiState.Content = LessonsUiState.Content(
        lessons = listOf(laterLesson),
        texts = emptyList(),
        start = LessonsUiState.LessonRequestStatus.Idle,
        bandLines = emptyList(),
        reviews = LessonsUiState.ReviewsLine.Due(count = 3, readFirst = null),
    )

    @Test
    fun `draws the next-step card on surface-sunken in the light theme`() {
        show(darkTheme = false)

        assertEquals(sunken.toArgb(), mostDrawnColorOf(SHOWN_LESSON_CARD))
    }

    @Test
    fun `draws the next-step card on surface-sunken in the dark theme`() {
        show(darkTheme = true)

        assertEquals(sunken.toArgb(), mostDrawnColorOf(SHOWN_LESSON_CARD))
    }

    @Test
    fun `draws the reviews row on surface-sunken in the light theme`() {
        show(darkTheme = false)

        assertEquals(sunken.toArgb(), mostDrawnColorOf(REVIEWS_ROW))
    }

    @Test
    fun `draws the reviews row on surface-sunken in the dark theme`() {
        show(darkTheme = true)

        assertEquals(sunken.toArgb(), mostDrawnColorOf(REVIEWS_ROW))
    }

    private fun show(darkTheme: Boolean) {
        composeRule.setContent {
            MyGameTheme(darkTheme = darkTheme) {
                sunken = MyGameTheme.colors.surfaceSunken
                LessonsScreen(
                    state = laterLessons,
                    onIntent = {},
                    onLessonOpen = {},
                    onTextOpen = {},
                    onReviewsOpen = {},
                )
            }
        }
    }

    private fun mostDrawnColorOf(tag: String): Int {
        val image: ImageBitmap = composeRule.onNodeWithTag(tag).performScrollTo().captureToImage()
        val pixels: IntArray = IntArray(image.width * image.height)
        image.readPixels(pixels)
        return pixels.toList()
            .groupingBy { pixel: Int -> pixel }
            .eachCount()
            .maxBy { entry: Map.Entry<Int, Int> -> entry.value }
            .key
    }
}
