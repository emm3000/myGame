package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.run.infrastructure.RecordFailures
import com.emm.mygame.ai.run.infrastructure.writingReasonOf

internal val draftingRecordFailures: RecordFailures =
    RecordFailures(DraftingFailure::RecordUnwritable, ::writingReasonOf)
