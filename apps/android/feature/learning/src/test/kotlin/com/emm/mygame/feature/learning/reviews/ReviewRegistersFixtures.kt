package com.emm.mygame.feature.learning.reviews

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import com.emm.mygame.core.designsystem.control.MyGameRegistering
import com.emm.mygame.core.designsystem.control.REGISTERING
import com.emm.mygame.core.designsystem.theme.MyGameTheme

internal val dealtSchool: ReviewUiState.Reviewing = ReviewUiState.Reviewing(
    walked = 1,
    dueCount = 2,
    card = ReviewUiState.ReviewCard.Recognition(
        wordId = schoolRecognition.wordId,
        word = schoolRecognition.word,
        frame = schoolRecognition.frame,
        choices = schoolRecognition.choices,
        chosen = null,
        openSpan = null,
        isShown = true,
        listen = quietListen,
    ),
    step = ReviewUiState.ReviewStep.Answering,
    isDealtFromStack = true,
)

internal fun drawReview(composeRule: ComposeContentTestRule, state: ReviewUiState) {
    composeRule.setContent {
        MyGameTheme {
            ReviewScreen(state = state, onIntent = { }, navigation = nowhere)
        }
    }
}

internal fun registeringNodesOf(composeRule: ComposeContentTestRule): List<MyGameRegistering> =
    composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(REGISTERING) and isPlaced, useUnmergedTree = true)
        .fetchSemanticsNodes()
        .map { node -> node.config[REGISTERING] }
