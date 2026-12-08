package com.emm.mygame.core.ui

import com.emm.mygame.core.designsystem.frame.MyGameFrame
import com.emm.mygame.core.designsystem.frame.MyGameFramePiece
import com.emm.mygame.core.designsystem.text.MyGameWordSupport
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.WordSupport

fun List<FrameSpan>.toMyGameFrame(markedSpans: Set<Int> = emptySet()): MyGameFrame =
    MyGameFrame(mapIndexed { index: Int, span: FrameSpan -> toFramePiece(span, isMarked = index in markedSpans) })

private fun toFramePiece(span: FrameSpan, isMarked: Boolean): MyGameFramePiece =
    MyGameFramePiece(text = span.text, support = span.support?.toMyGameSupport(), isMarked = isMarked)

fun WordSupport.toMyGameSupport(): MyGameWordSupport =
    MyGameWordSupport(isOnTap = shown == WordSupport.Shown.OnTap, text = text, languageTag = language.tag)

fun List<FrameSpan>.frameText(): String = joinToString(separator = "", transform = FrameSpan::text)
