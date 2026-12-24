package com.emm.mygame.feature.learning.reviews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mygame.core.model.learning.LessonId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ReviewRoute(
    dealt: DealtReviews,
    navigation: ReviewNavigation,
    modifier: Modifier = Modifier,
    viewModel: ReviewViewModel = koinViewModel { parametersOf(dealt) },
) {
    val state: ReviewUiState by viewModel.state.collectAsStateWithLifecycle()
    val currentOnLessonOpen: (LessonId) -> Unit by rememberUpdatedState(navigation.onLessonOpen)
    val currentOnTalkOpen: () -> Unit by rememberUpdatedState(navigation.onTalkOpen)
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.effects.collect { effect: ReviewEffect ->
                when (effect) {
                    is ReviewEffect.LessonStarted -> currentOnLessonOpen(effect.lesson)
                    ReviewEffect.TalkOpened -> currentOnTalkOpen()
                }
            }
        }
    }
    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(ReviewIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(ReviewIntent.ScreenHidden) }
    }
    ReviewScreen(
        state = state,
        onIntent = viewModel::onIntent,
        navigation = navigation,
        modifier = modifier,
        dealt = dealt,
    )
}
