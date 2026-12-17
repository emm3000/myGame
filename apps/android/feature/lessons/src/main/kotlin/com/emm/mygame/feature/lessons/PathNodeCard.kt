package com.emm.mygame.feature.lessons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.emm.mygame.core.designsystem.frame.MyGameCard
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.lessons.words.LessonVisit

internal const val PATH_CARD: String = "path_card"

@Composable
internal fun PathNodeCard(
    node: PathNode,
    content: LessonsUiState.Content,
    onIntent: (LessonsIntent) -> Unit,
    onLessonOpen: (LessonVisit.OfLesson) -> Unit,
    onTextOpen: (TextId) -> Unit,
    onReviewsOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy: PlayerCopy = rememberPlayerCopy()
    val isNow: Boolean = node.id == content.now
    MyGameCard(modifier = modifier.testTag(PATH_CARD)) {
        Column(
            verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3),
            modifier = Modifier.padding(vertical = MyGameSpacing.step3),
        ) {
            when (node) {
                is PathNode.Lesson ->
                    LessonCard(node = node, content = content, onIntent = onIntent, onLessonOpen = onLessonOpen)
                is PathNode.Reviews -> CardButton(
                    label = copy.reviewsLabelOf(node),
                    isNow = isNow,
                    onClick = {
                        node.readFirst?.let { lesson: LessonId -> onLessonOpen(LessonVisit.Study(lesson)) }
                            ?: onReviewsOpen()
                    },
                )
                is PathNode.Text -> CardButton(
                    label = copy.chrome(R.string.lessons_read_text),
                    isNow = isNow,
                    onClick = { onTextOpen(node.text) },
                )
            }
        }
    }
}

private fun PlayerCopy.reviewsLabelOf(node: PathNode.Reviews): MyGameLabel =
    if (node.readFirst == null) chrome(R.string.lessons_start_reviews) else chrome(R.string.lessons_lesson_read_words)
