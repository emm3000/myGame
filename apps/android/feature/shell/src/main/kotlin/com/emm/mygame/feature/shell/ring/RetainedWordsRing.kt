package com.emm.mygame.feature.shell.ring

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mygame.core.designsystem.navigation.MyGameRing
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.feature.shell.R
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun RetainedWordsRing(
    doesScreenReadLearner: Boolean,
    modifier: Modifier = Modifier,
    viewModel: RetainedWordsViewModel = koinViewModel { parametersOf(doesScreenReadLearner) },
) {
    val state: RetainedWordsUiState by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(RetainedWordsIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(RetainedWordsIntent.ScreenHidden) }
    }
    when (val ring: RetainedWordsUiState = state) {
        RetainedWordsUiState.Hidden -> Unit
        is RetainedWordsUiState.Shown -> MyGameRing(
            count = ring.count,
            total = ring.total,
            countBefore = ring.countBefore,
            label = chromeResource(
                R.string.shell_retained_words,
                "count" to ring.count.toString(),
                "total" to ring.total,
            ),
            modifier = modifier,
        )
    }
}
