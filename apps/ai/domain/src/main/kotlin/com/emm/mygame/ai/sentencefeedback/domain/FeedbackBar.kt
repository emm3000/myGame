package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.run.domain.DatasetId

data class FeedbackBar(
    val mostMissed: Int,
    val leastCaught: Int?,
    val leastLeftAlone: Int,
    val leastGoodCorrections: Int?,
)

private val datasetOfTheKind: DatasetId = DatasetId(name = "jfleg", version = 4)

private val barOfTheKind: FeedbackBar =
    FeedbackBar(mostMissed = 4, leastCaught = 28, leastLeftAlone = 11, leastGoodCorrections = null)

private val barOfTheCorrection: FeedbackBar =
    FeedbackBar(mostMissed = 4, leastCaught = null, leastLeftAlone = 14, leastGoodCorrections = 28)

fun barOf(dataset: DatasetId): FeedbackBar =
    if (dataset == datasetOfTheKind) barOfTheKind else barOfTheCorrection
