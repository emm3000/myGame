package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.EarlierJudgeRecord
import com.emm.mygame.ai.drafting.domain.FrameKey
import com.emm.mygame.ai.drafting.domain.JudgeIdentity
import com.emm.mygame.ai.drafting.domain.JudgedBefore
import com.emm.mygame.ai.drafting.domain.WordId
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

private const val HEADER_LINE: String =
    """{"line":"header","step":"judge","judge":"openai/gpt-oss-120b","prompt":"content-review-1",""" +
        """"start":"2026-12-05T08:30:00Z","parameters":{"maxCompletionTokens":512,"reasoningEffort":"low",""" +
        """"seed":7,"temperature":0.0,"topP":1.0},"judgeCap":{"requests":30,"tokens":100000},""" +
        """"judgeMost":{"requests":3,"tokens":9000},"skipped":[]}"""

private val identity = JudgeIdentity(
    prompt = PromptId("content-review-1"),
    judge = ModelId("openai/gpt-oss-120b"),
    parameters = ModelParameters(
        maxCompletionTokens = 512,
        reasoningEffort = ReasoningEffort.Low,
        seed = 7,
        temperature = 0.0,
        topP = 1.0,
    ),
)

class JudgedRowsReaderTest(@param:TempDir private val runs: Path) {
    @Test
    fun `an entry with a blank word id judged no row`() {
        val keep: String = """{"line":"entry","wordId":"keep","frame":"Keep the café.","verdict":"ok","failure":null}"""
        val noWord: String = """{"line":"entry","frame":"Hold on.","verdict":"not_speech","failure":null}"""
        val blankWord: String =
            """{"line":"entry","wordId":" ","frame":"Hold on.","verdict":null,"failure":"Timeout"}"""
        val lines: String = listOf(HEADER_LINE, keep, noWord, blankWord).joinToString("\n", postfix = "\n")
        Files.writeString(runs.resolve("20261205T083000Z-openai_gpt-oss-120b-content-review-1.jsonl"), lines)

        val outcome: Outcome<List<EarlierJudgeRecord>> = JudgedRowsReader(runs, TEST_JSON).read()

        val keepJudged = JudgedBefore(FrameKey(WordId("keep"), "Keep the café."), "ok")
        assertEquals(Outcome.Success(listOf(EarlierJudgeRecord(identity, listOf(keepJudged)))), outcome)
    }
}
