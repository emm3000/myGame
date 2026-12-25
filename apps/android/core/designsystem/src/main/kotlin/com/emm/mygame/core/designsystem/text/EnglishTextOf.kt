package com.emm.mygame.core.designsystem.text

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.withStyle

internal const val ENGLISH_TAG: String = "en"

fun englishTextOf(text: String): AnnotatedString = buildAnnotatedString { appendInLanguage(text, ENGLISH_TAG) }

internal fun AnnotatedString.inLanguage(languageTag: String?): AnnotatedString {
    if (languageTag == null) return this
    return buildAnnotatedString { appendInLanguage(this@inLanguage, languageTag) }
}

internal fun AnnotatedString.Builder.appendInLanguage(text: CharSequence, languageTag: String) {
    withStyle(SpanStyle(localeList = LocaleList(languageTag))) { append(text) }
}
