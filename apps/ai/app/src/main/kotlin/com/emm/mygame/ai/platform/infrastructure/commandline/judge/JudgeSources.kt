package com.emm.mygame.ai.platform.infrastructure.commandline.judge

import com.emm.mygame.ai.contentreview.infrastructure.ReviewPromptReader
import com.emm.mygame.ai.drafting.infrastructure.GatedDraftReader

data class JudgeSources(
    val prompts: ReviewPromptReader,
    val gatedDrafts: GatedDraftReader,
)
