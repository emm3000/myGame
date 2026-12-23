package com.emm.mygame.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.AnnotatedString
import com.emm.mygame.core.designsystem.text.spokenText
import com.emm.mygame.core.model.learning.WordSupport

@Composable
@ReadOnlyComposable
fun glossText(gloss: String): AnnotatedString =
    glossTextIn(language = currentCopyLanguage?.scaffold?.glossLanguage(), gloss = gloss)

fun glossTextIn(language: WordSupport.Language?, gloss: String): AnnotatedString =
    WordSupport(shown = WordSupport.Shown.Beside, text = gloss, language = language)
        .toMyGameSupport()
        .spokenText()

private fun ScaffoldLanguage.glossLanguage(): WordSupport.Language = when (this) {
    ScaffoldLanguage.Spanish -> WordSupport.Language.Spanish
    ScaffoldLanguage.None -> WordSupport.Language.English
}
