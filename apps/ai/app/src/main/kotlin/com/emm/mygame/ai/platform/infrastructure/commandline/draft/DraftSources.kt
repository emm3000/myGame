package com.emm.mygame.ai.platform.infrastructure.commandline.draft

import com.emm.mygame.ai.drafting.infrastructure.BriefReader
import com.emm.mygame.ai.drafting.infrastructure.DraftPromptReader

data class DraftSources(
    val prompts: DraftPromptReader,
    val briefs: BriefReader,
)
