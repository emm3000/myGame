package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.LessonId
import com.emm.mygame.ai.drafting.domain.WordId
import com.emm.mygame.ai.run.domain.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Files
import java.nio.file.Path

class DraftsFileTest {
    @TempDir
    private lateinit var runs: Path

    private val json: JsonMapper = JsonMapper.builder().build()

    @Test
    fun `the drafts are written as a list of wordId, fromLessonId and frame, the shape the api reads`() {
        val file: Path = runs.resolve("drafts.json")
        val drafts: List<Draft> = listOf(
            Draft(WordId("give"), LessonId("home-3"), "Give it."),
            Draft(WordId("take"), LessonId("home-4"), "Take it."),
        )

        val outcome: Outcome<Unit> = DraftsFile(json).write(file, drafts)

        val expected: JsonNode = json.readTree(
            """[{"wordId":"give","fromLessonId":"home-3","frame":"Give it."},""" +
                """{"wordId":"take","fromLessonId":"home-4","frame":"Take it."}]""",
        )
        assertEquals(Outcome.Success(Unit), outcome)
        assertEquals(expected, json.readTree(Files.readString(file)))
    }

    @Test
    fun `a file of drafts that already exists is never overwritten`() {
        val file: Path = Files.writeString(runs.resolve("drafts.json"), "[]")

        val give = Draft(WordId("give"), LessonId("home-3"), "Give it.")

        val outcome: Outcome<Unit> = DraftsFile(json).write(file, listOf(give))

        assertEquals(Outcome.Failure(DraftingFailure.DraftsUnwritable(file.toString(), "already exists")), outcome)
        assertEquals("[]", Files.readString(file))
    }
}
