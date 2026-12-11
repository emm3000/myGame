package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.Dataset
import com.emm.mygame.ai.contentreview.domain.Example
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.contentreview.domain.WorksheetRow
import com.emm.mygame.ai.run.domain.DatasetId
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tools.jackson.databind.node.ObjectNode
import java.nio.file.Files
import java.nio.file.Path

class DatasetReaderTest(@param:TempDir private val directory: Path) {
    private val reader: DatasetReader = DatasetReader(TEST_JSON)

    private fun fileHolding(fileName: String, text: String): Path =
        Files.writeString(directory.resolve(fileName), text)

    private fun readOf(fileName: String, dataset: ObjectNode): Outcome<Dataset> =
        reader.read(fileHolding(fileName, TEST_JSON.writeValueAsString(dataset)))

    private fun refusal(fileName: String, reason: String): Outcome<Dataset> =
        Outcome.Failure(RunFailure.DatasetUnreadable(directory.resolve(fileName).toString(), reason))

    @Test
    fun `a well-formed file answers its dataset, each example with its row, commit and label`() {
        val withoutGloss: ObjectNode = exampleNode("home-2", "card_sense")
        (withoutGloss.get("row") as ObjectNode).putNull("glossEs").putNull("definition")

        val outcome: Outcome<Dataset> = readOf(
            "content-review-v1.json",
            datasetNode("content-review", 1, exampleNode("home-1", "ok"), withoutGloss),
        )

        val row = WorksheetRow(
            wordId = "home",
            word = "home",
            frame = "When do you go home?",
            glossEs = "casa",
            definition = "the place where you live",
            anchorFrame = "I'm going home.",
            filledGaps = listOf("When do you go house?", "When do you go room?"),
        )
        val expected = Dataset(
            id = DatasetId(name = "content-review", version = 1),
            examples = listOf(
                Example(id = ExampleId("home-1"), row = row, commit = "8929d3492", label = Verdict.Ok),
                Example(
                    id = ExampleId("home-2"),
                    row = row.copy(glossEs = null, definition = null),
                    commit = "8929d3492",
                    label = Verdict.CardSense,
                ),
            ),
        )
        assertEquals(Outcome.Success(expected), outcome)
    }

    @Test
    fun `each of the six label names answers its own verdict`() {
        val labels: Map<String, Verdict> = mapOf(
            "ok" to Verdict.Ok,
            "gap_fit" to Verdict.GapFit,
            "card_sense" to Verdict.CardSense,
            "unadmitted_structure" to Verdict.UnadmittedStructure,
            "anchor_frame_copy" to Verdict.AnchorFrameCopy,
            "not_speech" to Verdict.NotSpeech,
        )
        val examples: Array<ObjectNode> = labels.keys.map { label: String -> exampleNode(label, label) }.toTypedArray()

        val outcome: Outcome<Dataset> = readOf("labels-v1.json", datasetNode("labels", 1, *examples))

        val read: Map<String, Verdict>? = (outcome as? Outcome.Success)?.value?.examples
            ?.associate { example: Example -> example.id.value to example.label }
        assertEquals(labels, read)
    }

    @Test
    fun `an unknown label answers a failure naming the file and the label`() {
        val outcome: Outcome<Dataset> =
            readOf("content-review-v1.json", datasetNode("content-review", 1, exampleNode("home-1", "fine")))

        assertEquals(refusal("content-review-v1.json", "unknown label at examples[0].label: fine"), outcome)
    }

    @Test
    fun `a missing dataset field answers a failure naming it`() {
        val dataset: ObjectNode = datasetNode("content-review", 1, exampleNode("home-1", "ok"))
        dataset.remove("name")

        val outcome: Outcome<Dataset> = readOf("content-review-v1.json", dataset)

        assertEquals(refusal("content-review-v1.json", "missing or not text: name"), outcome)
    }

    @Test
    fun `a missing version answers a failure naming it`() {
        val dataset: ObjectNode = datasetNode("content-review", 1, exampleNode("home-1", "ok"))
        dataset.remove("version")

        val outcome: Outcome<Dataset> = readOf("content-review-v1.json", dataset)

        assertEquals(refusal("content-review-v1.json", "missing or not a whole number: version"), outcome)
    }

    @Test
    fun `a version written as text answers a failure naming it`() {
        val dataset: ObjectNode = datasetNode("content-review", 1, exampleNode("home-1", "ok"))
        dataset.put("version", "1")

        val outcome: Outcome<Dataset> = readOf("content-review-v1.json", dataset)

        assertEquals(refusal("content-review-v1.json", "missing or not a whole number: version"), outcome)
    }

    @Test
    fun `a missing example field answers a failure naming its path`() {
        val second: ObjectNode = exampleNode("home-2", "ok")
        second.remove("commit")

        val outcome: Outcome<Dataset> =
            readOf("content-review-v1.json", datasetNode("content-review", 1, exampleNode("home-1", "ok"), second))

        assertEquals(refusal("content-review-v1.json", "missing or not text: examples[1].commit"), outcome)
    }

    @Test
    fun `a missing row field answers a failure naming its path`() {
        val example: ObjectNode = exampleNode("home-1", "ok")
        (example.get("row") as ObjectNode).remove("frame")

        val outcome: Outcome<Dataset> =
            readOf("content-review-v1.json", datasetNode("content-review", 1, example))

        assertEquals(refusal("content-review-v1.json", "missing or not text: examples[0].row.frame"), outcome)
    }

    @Test
    fun `a gloss left out, rather than null, answers a failure naming it`() {
        val example: ObjectNode = exampleNode("home-1", "ok")
        (example.get("row") as ObjectNode).remove("glossEs")

        val outcome: Outcome<Dataset> =
            readOf("content-review-v1.json", datasetNode("content-review", 1, example))

        assertEquals(refusal("content-review-v1.json", "missing or not text or null: examples[0].row.glossEs"), outcome)
    }

    @Test
    fun `a filled gap that is not text answers a failure naming the list`() {
        val example: ObjectNode = exampleNode("home-1", "ok")
        (example.get("row") as ObjectNode).putArray("filledGaps").add("When do you go house?").add(7)

        val outcome: Outcome<Dataset> =
            readOf("content-review-v1.json", datasetNode("content-review", 1, example))

        assertEquals(
            refusal("content-review-v1.json", "missing or not a list of text: examples[0].row.filledGaps"),
            outcome,
        )
    }

    @Test
    fun `an example whose word id is not its row's answers a failure naming both`() {
        val example: ObjectNode = exampleNode("home-1", "ok").put("wordId", "house")

        val outcome: Outcome<Dataset> =
            readOf("content-review-v1.json", datasetNode("content-review", 1, example))

        assertEquals(
            refusal("content-review-v1.json", "examples[0].wordId house is not its row's home"),
            outcome,
        )
    }

    @Test
    fun `a name other than the file name's answers a failure naming both`() {
        val outcome: Outcome<Dataset> =
            readOf("content-review-v1.json", datasetNode("content-reviews", 1, exampleNode("home-1", "ok")))

        assertEquals(
            refusal("content-review-v1.json", "name content-reviews is not the file name's content-review"),
            outcome,
        )
    }

    @Test
    fun `a version other than the file name's answers a failure naming both`() {
        val outcome: Outcome<Dataset> =
            readOf("content-review-v1.json", datasetNode("content-review", 2, exampleNode("home-1", "ok")))

        assertEquals(refusal("content-review-v1.json", "version 2 is not the file name's 1"), outcome)
    }

    @Test
    fun `malformed JSON answers a failure naming the file`() {
        val outcome: Outcome<Dataset> =
            reader.read(fileHolding("content-review-v1.json", """{"name": "content-review", "version": 1,"""))

        assertEquals(refusal("content-review-v1.json", "malformed JSON"), outcome)
    }

    @Test
    fun `JSON other than one object answers a failure naming the file`() {
        val outcome: Outcome<Dataset> = reader.read(fileHolding("content-review-v1.json", "[]"))

        assertEquals(refusal("content-review-v1.json", "not one JSON object"), outcome)
    }

    @Test
    fun `a file name other than name, version and json answers a failure naming the file`() {
        val names: List<String> = listOf("content-review.json", "content-review-v1.txt", " -v1.json", "x-v0.json")

        val outcomes: List<Outcome<Dataset>> = names.map { fileName: String ->
            readOf(fileName, datasetNode("x", 1, exampleNode("home-1", "ok")))
        }

        assertEquals(
            names.map { fileName: String -> refusal(fileName, "file name not <name>-v<version>.json") },
            outcomes,
        )
    }

    @Test
    fun `a blank example id answers a failure, never an exception`() {
        val outcome: Outcome<Dataset> =
            readOf("content-review-v1.json", datasetNode("content-review", 1, exampleNode(" ", "ok")))

        assertEquals(refusal("content-review-v1.json", "blank id at examples[0].id"), outcome)
    }

    @Test
    fun `an example id twice answers a failure naming it, never an exception`() {
        val outcome: Outcome<Dataset> = readOf(
            "content-review-v1.json",
            datasetNode("content-review", 1, exampleNode("home-1", "ok"), exampleNode("home-1", "gap_fit")),
        )

        assertEquals(refusal("content-review-v1.json", "example id twice: home-1"), outcome)
    }

    @Test
    fun `a dataset with no example answers a failure, never an exception`() {
        val outcome: Outcome<Dataset> = readOf("content-review-v1.json", datasetNode("content-review", 1))

        assertEquals(refusal("content-review-v1.json", "no examples"), outcome)
    }

    @Test
    fun `a file that cannot be read answers a failure naming it`() {
        val outcome: Outcome<Dataset> = reader.read(directory.resolve("content-review-v1.json"))

        assertEquals(refusal("content-review-v1.json", "unreadable file"), outcome)
    }
}
