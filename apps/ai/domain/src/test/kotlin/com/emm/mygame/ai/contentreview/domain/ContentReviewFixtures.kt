package com.emm.mygame.ai.contentreview.domain

fun homeRow(): WorksheetRow = WorksheetRow(
    wordId = "lesson-1-1",
    word = "home",
    frame = "When do you go ___?",
    glossEs = "hogar",
    definition = "the place where you live",
    anchorFrame = "This is my home.",
    filledGaps = listOf("When do you go school?", "When do you go office?"),
)

fun example(id: String, label: Verdict): Example =
    Example(id = ExampleId(id), row = homeRow(), commit = "9cef79824", label = label)

fun contentReviewV1(): DatasetId = DatasetId(name = "content-review", version = 1)
