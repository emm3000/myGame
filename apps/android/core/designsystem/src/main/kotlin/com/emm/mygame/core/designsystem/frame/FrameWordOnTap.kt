package com.emm.mygame.core.designsystem.frame

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import com.emm.mygame.core.designsystem.control.focusRingAround
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameRadii
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameStrokeWidths

@Composable
internal fun FrameWordOnTap(text: String, isMarked: Boolean, isOpen: Boolean, ink: TextStyle, onTap: () -> Unit) {
    val interactions: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactions.collectIsFocusedAsState()
    val ringColor: Color = ink.color
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minHeight = MyGameSizes.control)
            .focusRingAround(
                isFocused = isFocused,
                color = ringColor,
                horizontalReach = MyGameStrokeWidths.focus,
                verticalReach = -MyGameStrokeWidths.focus / 2,
                radius = MyGameRadii.sm,
            )
            .clickable(
                interactionSource = interactions,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onTap,
            )
            .semantics { selected = isOpen },
    ) {
        val link: TextStyle = ink.copy(textDecoration = TextDecoration.Underline)
        val style: TextStyle = if (isMarked) link.marked() else link
        MyGameText(
            text = text,
            style = style,
            color = ink.color,
            modifier = if (isMarked) Modifier.semantics { markedAs(text, style) } else Modifier,
        )
    }
}
