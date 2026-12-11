package com.emm.mygame.ai.run.infrastructure

import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode

internal fun treeOrNull(read: () -> JsonNode): JsonNode? = try {
    read()
} catch (ignored: JacksonException) {
    null
}
