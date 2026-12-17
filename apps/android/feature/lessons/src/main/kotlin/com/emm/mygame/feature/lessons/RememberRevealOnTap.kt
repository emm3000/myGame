package com.emm.mygame.feature.lessons

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

@Composable
internal fun rememberRevealOnTap(card: PathNodeId?): BringIntoViewRequester {
    val requester: BringIntoViewRequester = remember { BringIntoViewRequester() }
    val lastCard: MutableState<PathNodeId?> = remember { mutableStateOf(card) }
    LaunchedEffect(card) {
        if (card == lastCard.value) return@LaunchedEffect
        lastCard.value = card
        if (card != null) requester.bringIntoView()
    }
    return requester
}
