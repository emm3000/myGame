package com.emm.mygame.feature.lessons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
import com.emm.mygame.core.designsystem.frame.MyGameCard
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.core.ui.titledFinishLabelOf

@Composable
internal fun CaughtUpCard(
    caughtUp: LessonsUiState.CaughtUp,
    onTextOpen: (TextId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy: PlayerCopy = rememberPlayerCopy()
    MyGameCard(modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3),
            modifier = Modifier.padding(vertical = MyGameSpacing.step3),
        ) {
            MyGameText(
                text = copy.fixedCopy(R.string.lessons_caught_up),
                style = MyGameTypography.heading,
                color = MyGameTheme.colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            caughtUp.nextReview?.let { next: LessonsUiState.NextReview ->
                MyGameText(
                    label = copy.chrome {
                        titledFinishLabelOf(R.string.lessons_next_review, next.remaining, next.at, lessonsDurationCopy)
                    },
                    style = MyGameTypography.body,
                    color = MyGameTheme.colors.inkMuted,
                )
            }
            caughtUp.newestText?.let { text: PathNode.Text ->
                MyGameOutlinedDoor(
                    label = MyGameLabel(text = text.title, translation = null),
                    labelLineOf = ::englishTextOf,
                    onClick = { onTextOpen(text.text) },
                )
            }
        }
    }
}
