package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.infrastructure.PromptReader
import com.emm.mygame.ai.drafting.infrastructure.GatedDraftReader
import com.emm.mygame.ai.drafting.infrastructure.JudgedRowsReader

data class JudgeSources(
    val prompts: PromptReader,
    val gatedDrafts: GatedDraftReader,
    val judged: JudgedRowsReader,
)
