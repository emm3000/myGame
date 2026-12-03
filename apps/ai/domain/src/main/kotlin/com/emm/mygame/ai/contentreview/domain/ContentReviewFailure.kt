package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RunFailure

sealed interface ContentReviewFailure : RunFailure.FeatureFailure {
    data class PlaceholderNotInRow(val placeholder: String) : ContentReviewFailure {
        override val usage: RequestEnd = RequestEnd.NoUsage
    }

    data object TemplateBlank : ContentReviewFailure {
        override val usage: RequestEnd = RequestEnd.NoUsage
    }

    data class DatasetUnreadable(val file: String, val reason: String) : ContentReviewFailure {
        override val usage: RequestEnd = RequestEnd.NoUsage
    }

    data class PromptUnknown(val id: PromptId) : ContentReviewFailure {
        override val usage: RequestEnd = RequestEnd.NoUsage
    }

    data class EntryNotInDataset(val example: ExampleId) : ContentReviewFailure {
        override val usage: RequestEnd = RequestEnd.NoUsage
    }

    data class RecordOfAnotherDataset(val recordDataset: DatasetId, val dataset: DatasetId) : ContentReviewFailure {
        override val usage: RequestEnd = RequestEnd.NoUsage
    }

    data class RecordUnwritable(val file: String, val reason: String) : ContentReviewFailure {
        override val usage: RequestEnd = RequestEnd.NoUsage
    }
}
