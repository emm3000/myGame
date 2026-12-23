package com.emm.mygame.core.designsystem.text

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import com.emm.mygame.core.designsystem.art.MyGameIcon
import com.emm.mygame.core.designsystem.art.MyGameIcons
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.designsystem.theme.PreviewMyGame

@Composable
fun MyGameText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    BasicText(text = text, style = style.copy(color = color), modifier = modifier, onTextLayout = onTextLayout)
}

@Composable
fun MyGameText(
    text: AnnotatedString,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    inlineContent: MyGameInlineContent = noInlineContent,
) {
    BasicText(text = text, style = style.copy(color = color), modifier = modifier, inlineContent = inlineContent.byId)
}

@PreviewMyGame
@Composable
private fun MyGameTextPreview() {
    MyGamePreviewSurface {
        MyGameText(text = "At the market", style = MyGameTypography.title, color = MyGameTheme.colors.ink)
        MyGameText(text = "The bakery opens at seven.", style = MyGameTypography.body, color = MyGameTheme.colors.ink)
        MyGameText(
            text = buildAnnotatedString {
                append("Say ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("schedule") }
                append(" out loud.")
            },
            style = MyGameTypography.body,
            color = MyGameTheme.colors.inkMuted,
        )
    }
}

private const val CHECK_ICON_ID: String = "check"

private val previewInlineContent: MyGameInlineContent = MyGameInlineContent(
    byId = mapOf(
        CHECK_ICON_ID to InlineTextContent(
            placeholder = Placeholder(
                width = 1.em,
                height = 1.em,
                placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
            ),
        ) { _: String -> MyGameIcon(icon = MyGameIcons.check, tint = MyGameTheme.colors.ink) },
    ),
)

@PreviewMyGame
@Composable
private fun MyGameTextInlineContentPreview() {
    MyGamePreviewSurface {
        MyGameText(
            text = buildAnnotatedString {
                append("A check ")
                appendInlineContent(CHECK_ICON_ID, "check")
                append(" marks a right answer.")
            },
            style = MyGameTypography.body,
            color = MyGameTheme.colors.ink,
            inlineContent = previewInlineContent,
        )
    }
}
