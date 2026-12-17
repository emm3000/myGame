package com.emm.mygame.feature.lessons

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameSegment
import com.emm.mygame.core.designsystem.control.MyGameSegmentedChoice
import com.emm.mygame.core.designsystem.control.MyGameSegments
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.rememberPlayerCopy

@Composable
internal fun TopicNames(
    content: LessonsUiState.Content,
    onIntent: (LessonsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy: PlayerCopy = rememberPlayerCopy()
    val segments: List<MyGameSegment> = content.paths.map { path: TopicPath ->
        MyGameSegment(
            label = copy.topicLabelOf(path.topic),
            isChosen = path.topic == content.place.topic,
            onClick = { onIntent(LessonsIntent.TopicTapped(path.topic)) },
        )
    }
    MyGameSegmentedChoice(
        groupName = copy.chrome(R.string.lessons_lessons).spoken,
        segments = MyGameSegments(segments),
        modifier = modifier,
    )
}
