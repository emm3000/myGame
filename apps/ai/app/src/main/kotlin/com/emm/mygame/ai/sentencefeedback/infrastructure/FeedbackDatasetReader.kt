package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.infrastructure.DatasetFile
import com.emm.mygame.ai.run.infrastructure.Parsed
import com.emm.mygame.ai.run.infrastructure.filledTextAt
import com.emm.mygame.ai.run.infrastructure.filledTextsAt
import com.emm.mygame.ai.run.infrastructure.textAt
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackDataset
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackExample
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackLabel
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Path

class FeedbackDatasetReader(json: JsonMapper) {
    private val datasetFile: DatasetFile<FeedbackExample, FeedbackDataset> =
        DatasetFile(json, ::exampleOf, FeedbackExample::id, ::FeedbackDataset)

    fun read(file: Path): Outcome<FeedbackDataset> = datasetFile.read(file)
}

private fun exampleOf(node: JsonNode, path: String): Parsed<FeedbackExample> {
    val id: String = node.filledTextAt("id") ?: return Parsed.Refused("no id at $path")
    val sentence: String = node.filledTextAt("sentence") ?: return Parsed.Refused("no sentence at $path")
    val label: FeedbackLabel = node.textAt("label")?.let(feedbackLabelsByName::get)
        ?: return Parsed.Refused("no label natural or corrected at $path")
    val references: List<String> = node.filledTextsAt("references")?.takeIf(List<String>::isNotEmpty)
        ?: return Parsed.Refused("no list of references, each text, at $path")
    return Parsed.Read(FeedbackExample(id = ExampleId(id), sentence = sentence, references = references, label = label))
}
