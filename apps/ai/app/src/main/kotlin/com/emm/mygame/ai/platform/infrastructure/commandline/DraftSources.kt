package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.drafting.infrastructure.BriefReader
import com.emm.mygame.ai.drafting.infrastructure.DraftPromptReader
import com.emm.mygame.ai.drafting.infrastructure.DraftedBriefsReader

data class DraftSources(
    val prompts: DraftPromptReader,
    val briefs: BriefReader,
    val drafted: DraftedBriefsReader,
)
