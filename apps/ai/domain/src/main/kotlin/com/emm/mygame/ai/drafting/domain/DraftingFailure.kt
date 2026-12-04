package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RunFailure

sealed interface DraftingFailure : RunFailure.FeatureFailure {
    data class PlaceholderNotInBrief(val placeholder: String) : DraftingFailure {
        override val usage: RequestEnd = RequestEnd.NoUsage
    }

    data object TemplateBlank : DraftingFailure {
        override val usage: RequestEnd = RequestEnd.NoUsage
    }

    data class BriefsUnreadable(val file: String, val reason: String) : DraftingFailure {
        override val usage: RequestEnd = RequestEnd.NoUsage
    }

    data class NoBriefLeft(val skipped: List<BriefKey>) : DraftingFailure {
        override val usage: RequestEnd = RequestEnd.NoUsage
    }

    data class RecordUnreadable(val file: String, val reason: String) : DraftingFailure {
        override val usage: RequestEnd = RequestEnd.NoUsage
    }

    data class RecordUnwritable(val file: String, val reason: String) : DraftingFailure {
        override val usage: RequestEnd = RequestEnd.NoUsage
    }

    data class DraftsUnwritable(val file: String, val reason: String) : DraftingFailure {
        override val usage: RequestEnd = RequestEnd.NoUsage
    }
}
