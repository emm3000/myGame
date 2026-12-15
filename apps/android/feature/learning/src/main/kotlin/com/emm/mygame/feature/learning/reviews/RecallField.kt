package com.emm.mygame.feature.learning.reviews

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import com.emm.mygame.core.designsystem.field.MyGameTextField
import com.emm.mygame.core.model.learning.REVIEW_ANSWER_MAX_LENGTH
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.typing.AsTypedInput

@Composable
internal fun RecallField(
    typed: String,
    isReadOnly: Boolean,
    isBusy: Boolean,
    goIntent: ReviewIntent,
    onIntent: (ReviewIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus: FocusManager = LocalFocusManager.current
    AsTypedInput { asTyped: KeyboardOptions ->
        MyGameTextField(
            value = typed,
            label = fixedCopyResource(R.string.review_answer_label),
            isSecret = false,
            isReadOnly = isReadOnly,
            keyboardOptions = asTyped,
            onValueChange = { answer: String ->
                onIntent(ReviewIntent.AnswerChanged(answer.take(REVIEW_ANSWER_MAX_LENGTH)))
            },
            keyboardActions = KeyboardActions(
                onDone = {
                    if (!isBusy) {
                        onIntent(goIntent)
                        focus.clearFocus()
                    }
                },
            ),
            modifier = modifier,
        )
    }
}
