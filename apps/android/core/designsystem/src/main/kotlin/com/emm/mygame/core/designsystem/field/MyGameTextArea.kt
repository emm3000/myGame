package com.emm.mygame.core.designsystem.field

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameColors
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.MyGameRadii
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameStrokeWidths
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.designsystem.theme.PreviewMyGame

private const val TEXT_AREA_MIN_LINES: Int = 3

// BasicTextField's String overload is deprecated for TextFieldState; the text lives in the screen's UiState (MVI).
@Suppress("DEPRECATION")
@Composable
fun MyGameTextArea(
    value: String,
    label: MyGameLabel,
    isReadOnly: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
) {
    val colors: MyGameColors = MyGameTheme.colors
    val shape: Shape = RoundedCornerShape(MyGameRadii.md)
    val hiddenWhenTranslated: Modifier = if (label.translation == null) Modifier else Modifier.clearAndSetSemantics { }
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1), modifier = modifier.fillMaxWidth()) {
        MyGameText(
            label = label,
            style = MyGameTypography.label,
            color = colors.inkMuted,
            modifier = hiddenWhenTranslated,
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            readOnly = isReadOnly,
            singleLine = false,
            minLines = TEXT_AREA_MIN_LINES,
            textStyle = MyGameTypography.body.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.ink),
            keyboardOptions = keyboardOptions,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = label.spoken },
            decorationBox = { field ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = MyGameSizes.control)
                        .background(colors.surfaceRaised, shape)
                        .border(MyGameStrokeWidths.hairline, colors.lineStrong, shape)
                        .padding(horizontal = MyGameSpacing.step3, vertical = MyGameSpacing.step2),
                ) {
                    field()
                }
            },
        )
    }
}

private class TextAreaValues : PreviewParameterProvider<String> {

    override val values: Sequence<String> = sequenceOf(
        "",
        "I go home after work.",
        "On Sundays I walk to the old harbor with my sister, and we watch the boats come home before dinner.",
    )
}

@PreviewMyGame
@Composable
private fun MyGameTextAreaPreview(@PreviewParameter(TextAreaValues::class) value: String) {
    MyGamePreviewSurface {
        MyGameTextArea(
            value = value,
            label = MyGameLabel(text = "Your sentence", translation = null),
            isReadOnly = false,
            onValueChange = {},
        )
    }
}
