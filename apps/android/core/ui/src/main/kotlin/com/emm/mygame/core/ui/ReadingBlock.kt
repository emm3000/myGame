package com.emm.mygame.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.frame.MyGameBlock
import com.emm.mygame.core.designsystem.frame.MyGameBlockHue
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
    onSpanTap: (ReadingSpan) -> Unit,
    modifier: Modifier = Modifier,
    ground: MyGameFrameGround = MyGameFrameGround.Block,
    openSentence: Int? = null,
    underSentence: @Composable (sentence: Int) -> Unit = {},
) {
    val content: @Composable ColumnScope.() -> Unit = {
        sentences.sentences.indices.forEach { sentence: Int ->
            ReadingSentence(
                sentences = sentences,
                sentence = sentence,
                tapped = tapped,
                ground = ground,
                onSpanTap = onSpanTap,
                modifier = if (sentence == openSentence) Modifier.revealedOnce(sentence) else Modifier,
                under = { underSentence(sentence) },
            )
        }
    }
    when (ground) {
        MyGameFrameGround.Block -> MyGameBlock(hue = MyGameBlockHue.Peach, modifier = modifier, content = content)
        MyGameFrameGround.Sunken -> MyGameSunkenCard(modifier = modifier, content = content)
    }
}

@Composable
private fun ReadingSentence(
    sentences: ReadingSentences,
    sentence: Int,
    tapped: ReadingSpan?,
    ground: MyGameFrameGround,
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
                ground = ground,
            )
            if (tappedSpan != null) {
                sentences.sentences.supportOpenAt(tapped)?.let { support: WordSupport ->
                    MyGameSupportLine(support = support.toMyGameSupport(), ground = ground)
                }
            }
        }
        under()
    }
}

@Composable
private fun Modifier.revealedOnce(sentence: Int): Modifier = bringIntoViewRequester(rememberRevealOnce(sentence))
