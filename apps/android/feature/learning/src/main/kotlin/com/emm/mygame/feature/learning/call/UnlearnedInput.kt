package com.emm.mygame.feature.learning.call

import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSession

private val withoutLearning: PlatformTextInputInterceptor =
    PlatformTextInputInterceptor { request: PlatformTextInputMethodRequest, session: PlatformTextInputSession ->
        session.startInputMethod(
            PlatformTextInputMethodRequest { editorInfo: EditorInfo ->
                val connection: InputConnection = request.createInputConnection(editorInfo)
                editorInfo.imeOptions = editorInfo.imeOptions or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
                connection
            },
        )
    }

@Composable
internal fun UnlearnedInput(field: @Composable () -> Unit) {
    InterceptPlatformTextInput(withoutLearning, field)
}
