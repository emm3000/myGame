package com.emm.mygame.feature.school

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SchoolRoute(
    onLessonOpen: (LessonId) -> Unit,
    onLessonStart: (LessonId) -> Unit,
    onTextOpen: (TextId) -> Unit,
    onReviewsOpen: () -> Unit,
    modifier: Modifier = Modifier,
    placement: @Composable () -> Unit = {},
    ring: @Composable () -> Unit = {},
    viewModel: SchoolViewModel = koinViewModel(),
) {
    val state: SchoolUiState by viewModel.state.collectAsStateWithLifecycle()
    val currentOnLessonStart: (LessonId) -> Unit by rememberUpdatedState(onLessonStart)
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.effects.collect { effect: SchoolEffect ->
                when (effect) {
                    is SchoolEffect.LessonStarted -> currentOnLessonStart(effect.lesson)
                }
            }
        }
    }
    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(SchoolIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(SchoolIntent.ScreenHidden) }
    }
    SchoolScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onLessonOpen = onLessonOpen,
        modifier = modifier,
        onTextOpen = onTextOpen,
        onReviewsOpen = onReviewsOpen,
        placement = placement,
        ring = ring,
    )
}
