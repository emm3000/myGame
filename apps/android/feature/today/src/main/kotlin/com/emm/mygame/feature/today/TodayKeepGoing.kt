package com.emm.mygame.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.frame.MyGameFrameGround
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.ui.ReadingBlock
import com.emm.mygame.core.ui.ReadingSentences
import com.emm.mygame.core.ui.ReadingSpan
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.core.ui.frameText
import com.emm.mygame.core.ui.voice.VoiceControls
import com.emm.mygame.core.ui.voice.VoiceControlsTaps

@Composable
internal fun TodayKeepGoing(
    keepGoing: TodayUiState.KeepGoing,
    onIntent: (TodayIntent) -> Unit,
    onTextOpen: (TextId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        MyGameSectionTitle(label = chromeResource(R.string.today_keep_going))
        when (keepGoing) {
            is TodayUiState.KeepGoing.Text -> MyGameOutlinedDoor(
                label = MyGameLabel(text = keepGoing.title, translation = null),
                labelLineOf = ::englishTextOf,
                onClick = { onTextOpen(keepGoing.text) },
            )
            is TodayUiState.KeepGoing.Frames -> ReadingBlock(
                sentences = ReadingSentences(keepGoing.sentences, keepGoing.readWordSpans),
                tapped = keepGoing.tapped,
                onSpanTap = { at: ReadingSpan -> onIntent(TodayIntent.FrameWordTapped(at)) },
                ground = MyGameFrameGround.Sunken,
                openSentence = keepGoing.openIndex,
                underSentence = { sentence: Int ->
                    SayIt(
                        sentence = keepGoing.sentences[sentence].frameText(),
                        open = keepGoing.open.takeIf { sentence == keepGoing.openIndex },
                        onIntent = onIntent,
                    )
                },
            )
        }
    }
}

@Composable
private fun SayIt(
    sentence: String,
    open: TodayUiState.OpenSentence?,
    onIntent: (TodayIntent) -> Unit,
) {
    MyGameTextLink(
        label = fixedLabel(R.string.today_sentence_say),
        onClick = { onIntent(TodayIntent.SayTapped(sentence)) },
        modifier = Modifier.semantics { selected = open != null },
    )
    open?.let { held: TodayUiState.OpenSentence ->
        VoiceControls(
            state = held.voice,
            taps = VoiceControlsTaps(
                onListen = { onIntent(TodayIntent.ListenTapped) },
                onRecord = { onIntent(TodayIntent.RecordTapped) },
                onStop = { onIntent(TodayIntent.StopTapped) },
                onTakePlay = { onIntent(TodayIntent.PlayTakeTapped) },
                onRecordSettingsOpen = { onIntent(TodayIntent.RecordSettingsTapped) },
            ),
            busyDescription = chromeResource(R.string.today_waiting),
            durationCopy = todayDurationCopy,
        )
    }
}
