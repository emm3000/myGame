package com.emm.mygame.feature.learning.wordlist

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.navigation.MyGameTabHeader
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.words.WordGroup

@Composable
internal fun WordListScreen(
    group: WordGroup,
    state: WordListUiState,
    onIntent: (WordListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step6),
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = MyGameSpacing.step4,
                end = MyGameSpacing.step4,
                top = MyGameSpacing.step4,
                bottom = MyGameSpacing.step8,
            ),
    ) {
        MyGameTabHeader(title = chromeResource(group.title))
        MyGameSkeleton(
            isLoading = state == WordListUiState.Loading,
            loadingLabel = chromeResource(R.string.me_loading).spoken,
            blocks = wordListBlocks,
        ) {
            when (state) {
                WordListUiState.Loading -> Unit
                WordListUiState.Failed -> MyGameErrorBanner(
                    message = fixedCopyResource(R.string.review_unreachable),
                    actionLabel = chromeResource(R.string.review_retry),
                    onAction = { onIntent(WordListIntent.RetryTapped) },
                )
                is WordListUiState.Content -> ListedWords(content = state, onIntent = onIntent)
            }
        }
    }
}

@get:StringRes
private val WordGroup.title: Int
    get() = when (this) {
        WordGroup.ToWorkOn -> R.string.word_list_to_work_on
        WordGroup.CanRead -> R.string.word_list_can_read
        WordGroup.CanName -> R.string.word_list_can_name
        WordGroup.Learned -> R.string.word_list_learned
    }

private val wordListBlocks: MyGameSkeletonBlocks =
    MyGameSkeletonBlocks(listOf(MyGameSizes.placeCard, MyGameSizes.placeCard))
