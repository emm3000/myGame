package com.emm.mygame.core.network.learning

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.network.generated.models.FrameSpan as WireFrameSpan
import com.emm.mygame.core.network.generated.models.KeepGoingSpan as WireKeepGoingSpan
import com.emm.mygame.core.network.generated.models.WordSupport as WireWordSupport

internal fun List<WireFrameSpan>.toFrameSpans(): List<FrameSpan> =
    map { span: WireFrameSpan -> frameSpanOf(text = span.text, support = span.support) }

internal fun toKeepGoingSpan(span: WireKeepGoingSpan): KeepGoingSpan = KeepGoingSpan(
    span = frameSpanOf(text = span.text, support = span.support),
    isReadWord = span.isReadWord,
)

private fun frameSpanOf(text: String, support: WireWordSupport?): FrameSpan =
    FrameSpan(text = text, support = support?.toWordSupport())

internal fun WireWordSupport.toWordSupport(): WordSupport? {
    val knownShown: WordSupport.Shown = shown.toShown() ?: return null
    val knownLanguage: WordSupport.Language = language.toLanguage() ?: return null
    return WordSupport(shown = knownShown, text = text, language = knownLanguage)
}

private fun WireWordSupport.Shown.toShown(): WordSupport.Shown? = when (this) {
    WireWordSupport.Shown.beside -> WordSupport.Shown.Beside
    WireWordSupport.Shown.onTap -> WordSupport.Shown.OnTap
    WireWordSupport.Shown.unknown_default_open_api -> null
}

private fun WireWordSupport.Language.toLanguage(): WordSupport.Language? = when (this) {
    WireWordSupport.Language.es -> WordSupport.Language.Spanish
    WireWordSupport.Language.en -> WordSupport.Language.English
    WireWordSupport.Language.unknown_default_open_api -> null
}
