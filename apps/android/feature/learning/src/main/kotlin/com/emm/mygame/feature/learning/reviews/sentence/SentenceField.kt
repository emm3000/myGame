package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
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
    isBusy: Boolean,
    goIntent: ReviewIntent,
    onIntent: (ReviewIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus: FocusManager = LocalFocusManager.current
    val canSend: Boolean = !isBusy && typed.isNotBlank()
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
            keyboardActions = KeyboardActions(
                onDone = {
                    if (canSend) {
                        focus.clearFocus()
                        onIntent(goIntent)
                    } else {
                        defaultKeyboardAction(ImeAction.Done)
                    }
                },
            ),
        )
    }
}
