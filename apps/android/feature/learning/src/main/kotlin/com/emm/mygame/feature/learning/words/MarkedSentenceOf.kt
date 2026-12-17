package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.model.learning.KeepGoingSpan

private val readWordMark: SpanStyle = SpanStyle(fontWeight = FontWeight.SemiBold)

internal fun markedSentenceOf(sentence: List<KeepGoingSpan>): AnnotatedString = buildAnnotatedString {
    sentence.forEach { piece: KeepGoingSpan ->
        val text: AnnotatedString = englishTextOf(piece.span.text)
        if (piece.isReadWord) withStyle(readWordMark) { append(text) } else append(text)
    }
}
