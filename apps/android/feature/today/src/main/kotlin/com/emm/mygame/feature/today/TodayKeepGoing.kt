package com.emm.mygame.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.ui.ReadingBlock
import com.emm.mygame.core.ui.ReadingSentences
import com.emm.mygame.core.ui.ReadingSpan
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.frameText
import com.emm.mygame.core.ui.voice.SayIt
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
                openSentence = keepGoing.openIndex,
                underSentence = { sentence: Int ->
                    SayIt(
                        open = keepGoing.open.takeIf { sentence == keepGoing.openIndex },
                        onSay = { onIntent(TodayIntent.SayTapped(keepGoing.sentences[sentence].frameText())) },
                        taps = voiceTapsOf(onIntent),
                        busyDescription = chromeResource(R.string.today_waiting),
                        durationCopy = todayDurationCopy,
                    )
                },
            )
        }
    }
}

private fun voiceTapsOf(onIntent: (TodayIntent) -> Unit): VoiceControlsTaps = VoiceControlsTaps(
    onListen = { onIntent(TodayIntent.ListenTapped) },
    onRecord = { onIntent(TodayIntent.RecordTapped) },
    onStop = { onIntent(TodayIntent.StopTapped) },
    onTakePlay = { onIntent(TodayIntent.PlayTakeTapped) },
    onRecordSettingsOpen = { onIntent(TodayIntent.RecordSettingsTapped) },
)
