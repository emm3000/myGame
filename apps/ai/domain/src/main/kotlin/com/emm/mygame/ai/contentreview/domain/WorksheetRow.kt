package com.emm.mygame.ai.contentreview.domain

data class WorksheetRow(
    val wordId: String,
    val word: String,
    val frame: String,
    val glossEs: String?,
    val definition: String?,
    val anchorFrame: String,
    val filledGaps: List<String>,
)
