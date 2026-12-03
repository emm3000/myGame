package com.emm.mygame.ai.contentreview.infrastructure

import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode

val TEST_JSON: JsonMapper = JsonMapper.builder().build()

fun homeRowNode(): ObjectNode {
    val row: ObjectNode = TEST_JSON.createObjectNode()
        .put("wordId", "home")
        .put("word", "home")
        .put("frame", "When do you go home?")
        .put("glossEs", "casa")
        .put("definition", "the place where you live")
        .put("anchorFrame", "I'm going home.")
    row.putArray("filledGaps").add("When do you go house?").add("When do you go room?")
    return row
}

fun exampleNode(id: String, label: String): ObjectNode {
    val example: ObjectNode = TEST_JSON.createObjectNode()
        .put("id", id)
        .put("wordId", "home")
        .put("commit", "8929d3492")
    example.set("row", homeRowNode())
    example.put("label", label)
    return example
}

fun datasetNode(name: String, version: Int, vararg examples: ObjectNode): ObjectNode {
    val dataset: ObjectNode = TEST_JSON.createObjectNode().put("name", name).put("version", version)
    examples.fold(dataset.putArray("examples")) { array, example -> array.add(example) }
    return dataset
}
