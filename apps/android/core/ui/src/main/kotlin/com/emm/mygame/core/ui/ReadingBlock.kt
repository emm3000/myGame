package com.emm.mygame.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.frame.MyGameFrameGround
import com.emm.mygame.core.designsystem.frame.MyGameFrameText
import com.emm.mygame.core.designsystem.frame.MyGameSunkenCard
import com.emm.mygame.core.designsystem.text.MyGameSupportLine
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.WordSupport

@Composable
fun ReadingBlock(
    sentences: ReadingSentences,
    tapped: ReadingSpan?,
    openSentence: Int?,
    onSpanTap: (ReadingSpan) -> Unit,
    modifier: Modifier = Modifier,
    underSentence: @Composable (sentence: Int) -> Unit,
) {
    MyGameSunkenCard(modifier = modifier) {
        sentences.sentences.indices.forEach { sentence: Int ->
            ReadingSentence(
                sentences = sentences,
                sentence = sentence,
                tapped = tapped,
                onSpanTap = onSpanTap,
                modifier = if (sentence == openSentence) Modifier.revealedOnce(sentence) else Modifier,
                under = { underSentence(sentence) },
            )
        }
    }
}

@Composable
private fun ReadingSentence(
    sentences: ReadingSentences,
    sentence: Int,
    tapped: ReadingSpan?,
    onSpanTap: (ReadingSpan) -> Unit,
    modifier: Modifier = Modifier,
    under: @Composable () -> Unit,
) {
    val tappedSpan: Int? = tapped?.takeIf { at: ReadingSpan -> at.sentence == sentence }?.span
    Column(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3)) {
            MyGameFrameText(
                frame = sentences.sentences[sentence].toMyGameFrame(markedSpans = sentences.readWordSpansOf(sentence)),
                openPiece = tappedSpan,
                style = MyGameTypography.reading,
                onPieceTap = { span: Int -> onSpanTap(ReadingSpan(sentence, span)) },
                ground = MyGameFrameGround.Sunken,
            )
            if (tappedSpan != null) {
                sentences.sentences.supportOpenAt(tapped)?.let { support: WordSupport ->
                    MyGameSupportLine(support = support.toMyGameSupport(), ground = MyGameFrameGround.Sunken)
                }
            }
        }
        under()
    }
}

@Composable
private fun Modifier.revealedOnce(sentence: Int): Modifier = bringIntoViewRequester(rememberRevealOnce(sentence))
