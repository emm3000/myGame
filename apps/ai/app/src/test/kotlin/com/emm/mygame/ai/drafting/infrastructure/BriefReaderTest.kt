package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.Brief
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.LessonId
import com.emm.mygame.ai.drafting.domain.WordId
import com.emm.mygame.ai.run.domain.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Files
import java.nio.file.Path

class BriefReaderTest {
    @TempDir
    private lateinit var directory: Path

    private val reader = BriefReader(JsonMapper.builder().build())

    private fun briefsFile(text: String): Path = Files.writeString(directory.resolve("briefs.json"), text)

    private fun reasonOf(outcome: Outcome<List<Brief>>): String? =
        ((outcome as? Outcome.Failure)?.failure as? DraftingFailure.BriefsUnreadable)?.reason

    @Test
    fun `a file of the api's briefs reads into one brief each, in the file's order`() {
        val file: Path = briefsFile("[${briefJson("give", "home-3")}, ${briefJson("take", "home-4")}]")

        val outcome: Outcome<List<Brief>> = reader.read(file)

        val give = Brief(
            wordId = WordId("give"),
            lemma = "give",
            partOfSpeech = "verb",
            glossEs = "dar",
            definition = null,
            frames = listOf("Can you give me the keys?"),
            fromLessonId = LessonId("home-3"),
            cardWords = listOf("keys", "call"),
            frameWords = listOf("can", "you", "me", "the"),
        )
        assertEquals(listOf(WordId("give"), WordId("take")), (outcome as Outcome.Success).value.map(Brief::wordId))
        assertEquals(give, outcome.value.first())
    }

    @Test
    fun `a missing field, a field of another type or an unknown field names the brief and the field`() {
        val missing: String = briefJson("give", "home-3").replace("\"lemma\": \"give\",", "")
        val numbered: String = briefJson("give", "home-3").replace("\"keys\"", "3")
        val unknown: String = briefJson("give", "home-3").replace("{", "{\"gappedFrame\": \"x\",")

        val reasons: List<String?> = listOf(missing, numbered, unknown).map { brief: String ->
            reasonOf(reader.read(briefsFile("[$brief]")))
        }

        assertEquals(
            listOf(
                "brief 0: lemma is not text",
                "brief 0: cardWords is not a list of text",
                "brief 0: unknown field gappedFrame",
            ),
            reasons,
        )
    }

    @Test
    fun `a file that is not a list of briefs, holds none or holds one brief twice is unreadable`() {
        val texts: List<String> = listOf(
            "{",
            "{}",
            "[]",
            "[${briefJson("give", "home-3")}, ${briefJson("give", "home-3")}]",
        )

        val reasons: List<String?> = texts.map { text: String -> reasonOf(reader.read(briefsFile(text))) }

        assertEquals(
            listOf("malformed JSON", "not a list of briefs", "no brief", "give for home-3 given twice"),
            reasons,
        )
    }

    @Test
    fun `a file it cannot read answers a failure naming it`() {
        val absent: Path = directory.resolve("absent.json")

        val outcome: Outcome<List<Brief>> = reader.read(absent)

        val expected = DraftingFailure.BriefsUnreadable(absent.toString(), "cannot read the file")
        assertEquals(Outcome.Failure(expected), outcome)
    }
}
