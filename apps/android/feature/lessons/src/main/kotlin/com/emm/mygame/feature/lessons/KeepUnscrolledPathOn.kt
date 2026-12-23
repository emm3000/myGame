package com.emm.mygame.feature.lessons

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember

@Composable
internal fun KeepUnscrolledPathOn(firstItemShown: Int, list: LazyListState) {
    val openedOn: MutableIntState = remember(list) { mutableIntStateOf(firstItemShown) }
    LaunchedEffect(list, firstItemShown) {
        val isUnscrolled: Boolean =
            list.firstVisibleItemIndex == openedOn.intValue && list.firstVisibleItemScrollOffset == 0
        val isMoved: Boolean = openedOn.intValue != firstItemShown
        openedOn.intValue = firstItemShown
        if (isMoved && isUnscrolled) list.scrollToItem(firstItemShown)
    }
}
