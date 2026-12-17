package com.emm.mygame.feature.lessons.words

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import com.emm.mygame.core.designsystem.frame.MyGameFrame
import com.emm.mygame.core.designsystem.frame.MyGameFramePiece
import com.emm.mygame.core.designsystem.frame.MyGameFrameText
import com.emm.mygame.core.designsystem.text.MyGameSupportLine
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.ui.toMyGameSupport

@Composable
internal fun ColumnScope.LessonFrame(open: LessonWordsUiState.Open, onIntent: (LessonWordsIntent) -> Unit) {
    MyGameFrameText(
        frame = MyGameFrame(open.word.frame.map(::toFramePiece)),
        openPiece = (open.shownSupport as? LessonWordsUiState.ShownSupport.Frame)?.spanIndex,
        style = MyGameTypography.reading,
        onPieceTap = { spanIndex: Int ->
            onIntent(LessonWordsIntent.SupportTapped(LessonWordsUiState.ShownSupport.Frame(spanIndex)))
        },
        isMarkUnderlined = false,
    )
    open.openSupport?.let { support: WordSupport -> MyGameSupportLine(support = support.toMyGameSupport()) }
}

private fun toFramePiece(marked: KeepGoingSpan): MyGameFramePiece = MyGameFramePiece(
    text = marked.span.text,
    support = marked.span.support?.toMyGameSupport(),
    isMarked = marked.isReadWord,
)
