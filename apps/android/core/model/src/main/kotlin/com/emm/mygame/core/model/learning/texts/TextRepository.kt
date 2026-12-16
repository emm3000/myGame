package com.emm.mygame.core.model.learning.texts

import com.emm.mygame.core.model.learning.TextId

interface TextRepository {

    suspend fun readText(text: TextId): TextResult
}
