package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.ModelAnswer
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.RequestEnd

data class ModelDrafts(val sentences: List<String>, val servedModel: ModelId, override val usage: RequestEnd) :
    ModelAnswer
