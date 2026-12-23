package com.emm.mygame.core.designsystem.text

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString

data class MyGameWordSupport(val isOnTap: Boolean, val text: String, val languageTag: String?)

internal fun AnnotatedString.Builder.appendSupport(support: MyGameWordSupport) {
    val languageTag: String = support.languageTag ?: return append(support.text)
    appendInLanguage(support.text, languageTag)
}

fun MyGameWordSupport.spokenText(): AnnotatedString = buildAnnotatedString { appendSupport(this@spokenText) }
