package com.emm.mygame.core.designsystem.text

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.emm.mygame.core.designsystem.control.MyGameButton
import com.emm.mygame.core.designsystem.control.MyGameOutlinedButton
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.navigation.MyGameBackLink
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.designsystem.theme.PreviewMyGame

data class MyGameLabel(val text: String, val translation: String?, val translationLanguageTag: String? = null) {

    val spoken: String get() = listOfNotNull(text, translation).joinToString(separator = "\n")

    fun uppercase(): MyGameLabel = copy(text = text.uppercase(), translation = translation?.uppercase())
}

internal fun MyGameLabel.spokenText(): AnnotatedString {
    val scaffoldLine: String = translation ?: return AnnotatedString(text)
    val englishLine: AnnotatedString = AnnotatedString("$text\n").inLanguage(ENGLISH_TAG)
    return englishLine + AnnotatedString(scaffoldLine).inLanguage(translationLanguageTag)
}

@Composable
fun MyGameText(label: MyGameLabel, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    MyGameText(
        label = label,
        style = style,
        color = color,
        styledLineOf = { line: String -> AnnotatedString(line) },
        modifier = modifier,
    )
}

@Composable
fun MyGameText(
    label: MyGameLabel,
    style: TextStyle,
    color: Color,
    styledLineOf: (String) -> AnnotatedString,
    modifier: Modifier = Modifier,
) {
    val translation: String? = label.translation
    if (translation == null) {
        MyGameText(text = styledLineOf(label.text), style = style, color = color, modifier = modifier)
        return
    }
    Column(horizontalAlignment = alignmentOf(style.textAlign), modifier = modifier) {
        MyGameText(text = styledLineOf(label.text).inLanguage(ENGLISH_TAG), style = style, color = color)
        MyGameText(
            text = styledLineOf(translation).inLanguage(label.translationLanguageTag),
            style = translationStyleOf(style),
            color = color,
        )
    }
}

private fun translationStyleOf(style: TextStyle): TextStyle =
    MyGameTypography.caption.copy(textAlign = style.textAlign, textDecoration = style.textDecoration)

private fun alignmentOf(textAlign: TextAlign): Alignment.Horizontal = when (textAlign) {
    TextAlign.Center -> Alignment.CenterHorizontally
    TextAlign.End, TextAlign.Right -> Alignment.End
    else -> Alignment.Start
}

@PreviewMyGame
@Composable
private fun MyGameLabelPreview() {
    MyGamePreviewSurface {
        MyGameText(
            label = MyGameLabel(text = "Report", translation = "Informe"),
            style = MyGameTypography.display,
            color = MyGameTheme.colors.ink,
        )
        MyGameButton(
            label = MyGameLabel(text = "Start reviews", translation = "Empezar a repasar"),
            isBusy = false,
            busyDescription = MyGameLabel(text = "Waiting", translation = null),
            onClick = {},
        )
        MyGameOutlinedButton(
            label = MyGameLabel(text = "Close the lesson", translation = "Cerrar la lección"),
            isBusy = false,
            busyDescription = MyGameLabel(text = "Waiting", translation = null),
            onClick = {},
        )
        MyGameTextLink(label = MyGameLabel(text = "All your words", translation = "Todas tus palabras"), onClick = {})
        MyGameBackLink(label = MyGameLabel(text = "Home", translation = "Inicio"), isEnabled = true, onClick = {})
    }
}

@PreviewMyGame
@Composable
private fun MyGameLabelStyledLinesPreview() {
    MyGamePreviewSurface {
        MyGameText(
            label = MyGameLabel(text = "Ready tomorrow 09:30", translation = "Lista mañana 09:30"),
            style = MyGameTypography.caption,
            color = MyGameTheme.colors.inkMuted,
            styledLineOf = ::boldFiguresOf,
        )
    }
}

private val previewFigure: Regex = Regex("\\d+")

private fun boldFiguresOf(line: String): AnnotatedString = buildAnnotatedString {
    append(line)
    previewFigure.findAll(line).forEach { match: MatchResult ->
        addStyle(SpanStyle(fontWeight = FontWeight.Bold), start = match.range.first, end = match.range.last + 1)
    }
}
