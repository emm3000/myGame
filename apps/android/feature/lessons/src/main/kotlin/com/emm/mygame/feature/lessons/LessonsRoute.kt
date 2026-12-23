package com.emm.mygame.feature.lessons

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.feature.lessons.words.LessonVisit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LessonsRoute(
    onLessonOpen: (LessonVisit.OfLesson) -> Unit,
    onLessonStart: (LessonId) -> Unit,
    onTextOpen: (TextId) -> Unit,
    onReviewsOpen: () -> Unit,
    isOpen: () -> Boolean,
    modifier: Modifier = Modifier,
    placement: (@Composable () -> Unit)? = null,
    viewModel: LessonsViewModel = koinViewModel(),
) {
    val state: LessonsUiState by viewModel.state.collectAsStateWithLifecycle()
    val currentOnLessonStart: (LessonId) -> Unit by rememberUpdatedState(onLessonStart)
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.effects.collect { effect: LessonsEffect ->
                when (effect) {
                    is LessonsEffect.LessonStarted -> currentOnLessonStart(effect.lesson)
                }
            }
        }
    }
    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(LessonsIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(LessonsIntent.ScreenHidden) }
    }
    val currentIsOpen: () -> Boolean by rememberUpdatedState(isOpen)
    DisposableEffect(viewModel, isOpen()) {
        onDispose {
            if (!currentIsOpen()) viewModel.onIntent(LessonsIntent.ScreenLeft)
        }
    }

    LessonsScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onLessonOpen = onLessonOpen,
        modifier = modifier,
        onTextOpen = onTextOpen,
        onReviewsOpen = onReviewsOpen,
        placement = placement,
    )
}
