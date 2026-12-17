package com.emm.mygame.feature.lessons.words

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import com.emm.mygame.core.designsystem.art.MyGameArt
import com.emm.mygame.core.designsystem.art.MyGameWordArt
import com.emm.mygame.core.designsystem.frame.MyGameBlock
import com.emm.mygame.core.designsystem.frame.MyGameFrame
import com.emm.mygame.core.designsystem.frame.MyGameFramePiece
import com.emm.mygame.core.designsystem.frame.MyGameFrameText
import com.emm.mygame.core.designsystem.frame.blockHueOf
import com.emm.mygame.core.designsystem.text.MyGameSupportLine
import com.emm.mygame.core.designsystem.text.wordStyle
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.toMyGameFrame
import com.emm.mygame.core.ui.toMyGameSupport
import com.emm.mygame.core.ui.voice.VoiceControls
import com.emm.mygame.core.ui.voice.VoiceControlsTaps
import com.emm.mygame.feature.lessons.R
import com.emm.mygame.feature.lessons.lessonsDurationCopy

internal const val WORD_SILHOUETTE: String = "word_silhouette"

@Composable
internal fun ReadingWordBlock(
    reading: LessonWordsUiState.Reading,
    onIntent: (LessonWordsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        WordBlock(reading = reading, onIntent = onIntent)
        VoiceControls(
            state = reading.voice,
            taps = VoiceControlsTaps(
                onListen = { onIntent(LessonWordsIntent.ListenTapped) },
                onRecord = { onIntent(LessonWordsIntent.RecordTapped) },
                onStop = { onIntent(LessonWordsIntent.StopTapped) },
                onTakePlay = { onIntent(LessonWordsIntent.PlayTakeTapped) },
                onRecordSettingsOpen = { onIntent(LessonWordsIntent.RecordSettingsTapped) },
            ),
            busyDescription = chromeResource(R.string.lessons_waiting),
            durationCopy = lessonsDurationCopy,
        )
        key(reading.word.id) {
            OwnSentenceBlock(sentence = reading.ownSentence, onIntent = onIntent)
        }
    }
}

@Composable
private fun WordBlock(
    reading: LessonWordsUiState.Reading,
    onIntent: (LessonWordsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val word: LearnerSnapshot.WordReading = reading.word
    MyGameBlock(
        hue = blockHueOf(reading.index),
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        wordArtOf(word.word)?.let { art: MyGameArt ->
            MyGameWordArt(art = art, modifier = Modifier.semantics { testTag = WORD_SILHOUETTE })
        }
        WordHeading(
            word = word,
            isOpen = reading.shownSupport == LessonWordsUiState.ShownSupport.Word,
            onIntent = onIntent,
        )
        MyGameFrameText(
            frame = word.frame.toMyGameFrame(),
            openPiece = (reading.shownSupport as? LessonWordsUiState.ShownSupport.Frame)?.spanIndex,
            style = MyGameTypography.reading,
            onPieceTap = { spanIndex: Int ->
                onIntent(LessonWordsIntent.SupportTapped(LessonWordsUiState.ShownSupport.Frame(spanIndex)))
            },
        )
        reading.openSupport?.let { support: WordSupport -> MyGameSupportLine(support = support.toMyGameSupport()) }
    }
}

@Composable
private fun WordHeading(
    word: LearnerSnapshot.WordReading,
    isOpen: Boolean,
    onIntent: (LessonWordsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    MyGameFrameText(
        frame = MyGameFrame(listOf(MyGameFramePiece(text = word.word, support = word.support?.toMyGameSupport()))),
        openPiece = if (isOpen) 0 else null,
        style = wordStyle(),
        onPieceTap = { onIntent(LessonWordsIntent.SupportTapped(LessonWordsUiState.ShownSupport.Word)) },
        modifier = modifier.semantics { heading() },
    )
}
