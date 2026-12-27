package com.emm.mygame.ai.call.infrastructure

import com.emm.mygame.ai.call.domain.CallDataset
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

private val scripted: String = """
    {"name": "scripted", "version": 1, "examples": [{
      "id": "call-1-reply-2", "kind": "plain",
      "phrases": [{"text": "work out", "forms": ["work out", "worked out"], "mayStandApart": true}],
      "exchanges": [{"reply": "Hi Dana.", "line": "Is it ready?"}],
      "reply": "No.", "unsaid": ["work out"], "isLast": false
    }]}
""".trimIndent()

class CallDatasetReaderTest(@param:TempDir private val folder: Path) {
    @Test
    fun `reads an example`() {
        assertTrue(read(scripted) is Outcome.Success)
    }

    @Test
    fun `refuses an example that breaks the format, naming what and where`() {
        val reasonsByBreak: Map<Pair<String, String>, String> = mapOf(
            ("\"plain\"" to "\"angry\"") to "no known kind of reply at examples[0]",
            ("\"mayStandApart\": true" to "\"mayStandApart\": 1") to
                "no true or false mayStandApart at phrases[0] of examples[0]",
            ("\"line\": \"Is it ready?\"" to "\"line\": \"\"") to "no line at exchanges[0] of examples[0]",
            ("\"unsaid\": [\"work out\"]" to "\"unsaid\": [\"run out\"]") to
                "no list of unsaid phrases, each one of the phrases of examples[0]",
            ("\"isLast\": false" to "\"isLast\": \"no\"") to "no true or false isLast of examples[0]",
        )

        val reasons: List<String?> = reasonsByBreak.keys.map { (from: String, to: String) ->
            val outcome: Outcome<CallDataset> = read(scripted.replace(from, to))
            ((outcome as? Outcome.Failure)?.failure as? RunFailure.DatasetUnreadable)?.reason
        }

        assertEquals(reasonsByBreak.values.toList(), reasons)
    }

    private fun read(text: String): Outcome<CallDataset> =
        CallDatasetReader(TEST_JSON).read(Files.writeString(folder.resolve("scripted-v1.json"), text))
}
