package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.contentreview.domain.WorksheetRow

sealed interface GatedDraft {
    val draft: Draft

    data class Failed(override val draft: Draft, val failures: List<String>) : GatedDraft {
        init {
            require(failures.isNotEmpty()) { "A draft the gate failed names at least one failure" }
        }
    }

    data class Passed(override val draft: Draft, val row: WorksheetRow) : GatedDraft
}
