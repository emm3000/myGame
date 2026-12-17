package com.emm.mygame.core.designsystem.navigation

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import com.emm.mygame.core.designsystem.control.focusRingAround
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.MyGameRadii
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.designsystem.theme.isLargeType

@Composable
fun MyGamePathNode(
    title: MyGameLabel,
    mark: MyGamePathMark,
    step: MyGamePathStep,
    turn: MyGamePathTurn,
    isOpen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    stepLabel: String? = null,
    titleLineOf: (String) -> AnnotatedString = ::AnnotatedString,
) {
    val interactions: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactions.collectIsFocusedAsState()
    Box(
        contentAlignment = BiasAlignment(horizontalBias = turn.shareOfRoom * 2 - 1, verticalBias = 0f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MyGameSpacing.step2),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth(if (isLargeType()) 1f else PATH_NODE_SHARE)
                .focusRingAround(
                    isFocused = isFocused,
                    color = MyGameTheme.colors.focus,
                    horizontalReach = MyGameSpacing.step1,
                    verticalReach = MyGameSpacing.step1,
                    radius = MyGameRadii.lg,
                )
                .clip(RoundedCornerShape(MyGameRadii.lg))
                .tellsOpening(isOpen = isOpen, stepLabel = stepLabel, onToggle = onClick)
                .clickable(
                    interactionSource = interactions,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick,
                ),
        ) {
            MyGamePathDisk(mark = mark, step = step)
            MyGameText(
                label = title,
                style = MyGameTypography.title,
                color = MyGameTheme.colors.ink,
                styledLineOf = titleLineOf,
                modifier = Modifier.weight(1f).padding(vertical = MyGameSpacing.step2),
            )
        }
    }
}

private fun Modifier.tellsOpening(isOpen: Boolean, stepLabel: String?, onToggle: () -> Unit): Modifier =
    semantics(mergeDescendants = true) {
        if (stepLabel != null) stateDescription = stepLabel
        val toggle: () -> Boolean = {
            onToggle()
            true
        }
        if (isOpen) collapse(action = toggle) else expand(action = toggle)
    }

@PreviewMyGame
@Composable
private fun MyGamePathNodePreview() {
    MyGamePreviewSurface {
        MyGamePathStep.entries.forEachIndexed { index: Int, step: MyGamePathStep ->
            if (index > 0) MyGamePathLine(from = pathTurnOf(index - 1), to = pathTurnOf(index))
            MyGamePathNode(
                title = MyGameLabel(text = "A busy week", translation = null),
                mark = MyGamePathMark.Number(number = index + 1, spoken = "Lesson ${index + 1}"),
                step = step,
                turn = pathTurnOf(index),
                isOpen = step == MyGamePathStep.Now,
                onClick = {},
                stepLabel = step.name,
                titleLineOf = ::englishTextOf,
            )
        }
    }
}
