package com.emm.mygame.feature.lessons

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameOutlinedButton
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.rememberPlayerCopy

@Composable
internal fun WayToNow(now: PathNode, onIntent: (LessonsIntent) -> Unit, modifier: Modifier = Modifier) {
    val copy: PlayerCopy = rememberPlayerCopy()
    MyGameOutlinedButton(
        label = when (now) {
            is PathNode.Lesson -> copy.chrome(R.string.lessons_go_to_lesson, "number" to now.number.toString())
            is PathNode.Reviews, is PathNode.Text -> copy.chrome(R.string.lessons_go_to_reviews)
        },
        isBusy = false,
        busyDescription = copy.chrome(R.string.lessons_waiting),
        onClick = { onIntent(LessonsIntent.NowTapped) },
        modifier = modifier,
    )
}
