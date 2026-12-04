package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.RunFailure

sealed interface DraftingFailure : RunFailure.FeatureFailure {
    data class PlaceholderNotInBrief(val placeholder: String) : DraftingFailure

    data object TemplateBlank : DraftingFailure

    data class BriefsUnreadable(val file: String, val reason: String) : DraftingFailure

    data class GatedDraftsUnreadable(val file: String, val reason: String) : DraftingFailure

    data class NoBriefLeft(val skipped: List<BriefKey>) : DraftingFailure

    data class RecordUnreadable(val file: String, val reason: String) : DraftingFailure

    data class RecordUnwritable(val file: String, val reason: String) : DraftingFailure

    data class DraftsUnwritable(val file: String, val reason: String) : DraftingFailure
}
