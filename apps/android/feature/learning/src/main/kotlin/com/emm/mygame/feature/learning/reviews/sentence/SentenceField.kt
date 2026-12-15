package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
    onIntent: (ReviewIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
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
