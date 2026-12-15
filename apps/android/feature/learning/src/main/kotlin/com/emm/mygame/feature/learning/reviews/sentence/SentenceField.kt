package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import com.emm.mygame.core.designsystem.field.MyGameTextArea
import com.emm.mygame.core.model.learning.REVIEW_ANSWER_MAX_LENGTH
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.typing.AsTypedInput

@Composable
internal fun SentenceField(
    typed: String,
    isReadOnly: Boolean,
    isSent: Boolean,
    onIntent: (ReviewIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus: FocusManager = LocalFocusManager.current
    LaunchedEffect(isSent) {
        if (isSent) focus.clearFocus()
    }
    AsTypedInput { asTyped: KeyboardOptions ->
        MyGameTextArea(
            value = typed,
            label = fixedLabel(R.string.review_sentence_label),
            isReadOnly = isReadOnly,
            onValueChange = { sentence: String ->
                onIntent(ReviewIntent.AnswerChanged(sentence.take(REVIEW_ANSWER_MAX_LENGTH)))
            },
            modifier = modifier,
            keyboardOptions = asTyped,
        )
    }
}
