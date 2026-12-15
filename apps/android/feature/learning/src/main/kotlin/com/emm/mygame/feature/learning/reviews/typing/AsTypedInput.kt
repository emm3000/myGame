package com.emm.mygame.feature.learning.reviews.typing

import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSession
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType

private val asTypedOptions: KeyboardOptions = KeyboardOptions(
    capitalization = KeyboardCapitalization.None,
    autoCorrectEnabled = false,
    keyboardType = KeyboardType.PasswordVisible,
    imeAction = ImeAction.Done,
)

private val withoutSuggestions: PlatformTextInputInterceptor =
    PlatformTextInputInterceptor { request: PlatformTextInputMethodRequest, session: PlatformTextInputSession ->
        session.startInputMethod(
            PlatformTextInputMethodRequest { editorInfo: EditorInfo ->
                val connection: InputConnection = request.createInputConnection(editorInfo)
                editorInfo.inputType = editorInfo.inputType or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                connection
            },
        )
    }

@Composable
internal fun AsTypedInput(field: @Composable (KeyboardOptions) -> Unit) {
    InterceptPlatformTextInput(withoutSuggestions) { field(asTypedOptions) }
}
