package com.emm.mygame.feature.lessons.words.aloud

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameSwitchRow
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.frame.MyGameBlock
import com.emm.mygame.core.designsystem.frame.blockHueOf
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.text.spokenText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.core.ui.toMyGameSupport
import com.emm.mygame.core.ui.voice.VoiceControls
import com.emm.mygame.core.ui.voice.VoiceControlsTaps
import com.emm.mygame.feature.lessons.R
import com.emm.mygame.feature.lessons.lessonsDurationCopy
import com.emm.mygame.feature.lessons.words.LessonFrame
import com.emm.mygame.feature.lessons.words.LessonListenButton
import com.emm.mygame.feature.lessons.words.LessonWordsIntent
import com.emm.mygame.feature.lessons.words.LessonWordsUiState
import com.emm.mygame.feature.lessons.words.gappedSentence

@Composable
internal fun OutLoudPart(
    outLoud: LessonWordsUiState.OutLoud,
    onIntent: (LessonWordsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        MyGameSwitchRow(
            label = fixedLabel(R.string.lessons_aloud_quiet),
            isChecked = outLoud.isQuiet,
            onCheckedChange = { isQuiet: Boolean -> onIntent(LessonWordsIntent.QuietSwitched(isQuiet)) },
        )
        MyGameBlock(
            hue = blockHueOf(outLoud.index),
            modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        ) {
            if (outLoud.isSentenceShown) ShownSentence(outLoud = outLoud, onIntent = onIntent) else ToSay(outLoud)
        }
        if (outLoud.isSentenceShown) {
            SentenceVoice(outLoud = outLoud, onIntent = onIntent)
            if (outLoud.offersOwnSentence) {
                key(outLoud.word.id) { OwnSentencePractice(sentence = outLoud.ownSentence, onIntent = onIntent) }
            }
        }
    }
}

@Composable
private fun ColumnScope.ToSay(outLoud: LessonWordsUiState.OutLoud) {
    Cue(text = fixedCopyResource(R.string.lessons_aloud_say))
    outLoud.word.support?.let { meaning: WordSupport ->
        MyGameText(
            text = meaning.toMyGameSupport().spokenText(),
            style = MyGameTypography.headline,
            color = MyGameTheme.colors.onBlock,
            modifier = Modifier.semantics { heading() },
        )
    }
    MyGameText(
        text = englishTextOf(outLoud.word.gappedSentence()),
        style = MyGameTypography.reading,
        color = MyGameTheme.colors.onBlock,
    )
}

@Composable
private fun ColumnScope.ShownSentence(outLoud: LessonWordsUiState.OutLoud, onIntent: (LessonWordsIntent) -> Unit) {
    if (!outLoud.isQuiet) Cue(text = fixedCopyResource(R.string.lessons_aloud_again))
    LessonFrame(open = outLoud, onIntent = onIntent)
    outLoud.word.support?.let { meaning: WordSupport ->
        MyGameText(
            text = meaning.toMyGameSupport().spokenText(),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.onBlockMuted,
        )
    }
}

@Composable
private fun Cue(text: String, modifier: Modifier = Modifier) {
    MyGameText(text = text, style = MyGameTypography.label, color = MyGameTheme.colors.onBlock, modifier = modifier)
}

@Composable
private fun SentenceVoice(outLoud: LessonWordsUiState.OutLoud, onIntent: (LessonWordsIntent) -> Unit) {
    if (outLoud.isQuiet) return LessonListenButton(voice = outLoud.voice, onIntent = onIntent)
    VoiceControls(
        state = outLoud.voice,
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
}

@Composable
private fun OwnSentencePractice(sentence: OwnSentence?, onIntent: (LessonWordsIntent) -> Unit) {
    if (sentence != null) return OwnSentenceBlock(sentence = sentence, onIntent = onIntent)
    MyGameTextLink(
        label = fixedLabel(R.string.lessons_sentence_open),
        onClick = { onIntent(LessonWordsIntent.OwnSentenceOpened) },
    )
}
