package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.DatasetId
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.RunFailure

sealed interface ContentReviewFailure : RunFailure.FeatureFailure {
    data class PlaceholderNotInRow(val placeholder: String) : ContentReviewFailure

    data object TemplateBlank : ContentReviewFailure

    data class EntryNotInDataset(val example: ExampleId) : ContentReviewFailure

    data class RecordOfAnotherDataset(val recordDataset: DatasetId, val dataset: DatasetId) : ContentReviewFailure
}
