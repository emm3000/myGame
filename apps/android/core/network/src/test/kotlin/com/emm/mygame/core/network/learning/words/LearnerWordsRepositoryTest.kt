package com.emm.mygame.core.network.learning.words

import com.emm.mygame.core.model.account.PlayerChromePhase
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.network.SignedInRepositoryFixture
import com.emm.mygame.core.network.account.LanguageAnswer
import com.emm.mygame.core.network.account.PlayerLanguages
import com.emm.mygame.core.network.account.ScaffoldVersion
import com.emm.mygame.core.network.apiRepositories
import com.emm.mygame.core.network.methodAndPath
import com.emm.mygame.core.network.platform.TokenStore
import com.emm.mygame.core.network.platform.slowMachineEndpoint
import com.emm.mygame.core.network.takeRequestWithin
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Test

class LearnerWordsRepositoryTest : SignedInRepositoryFixture() {

    @Test
    fun `reads the words, the ones to work on, the ones learned last and how many are kept`() = runTest {
        api.enqueue(json(200, answerOf(meaning = "fecha límite")))

        val store: TokenStore = signedIn()
        val words: LearnerWordsRepository = words(store, languagesNaming(PlayerScaffold.Spanish, store))

        assertEquals(LearnerWordsResult.Read(deadlineWords), words.readWords())
    }

    @Test
    fun `reads an answer with no word to work on`() = runTest {
        api.enqueue(json(200, NO_WORDS))

        assertEquals(LearnerWordsResult.Read(noWords), words().readWords())
    }

    @Test
    fun `asks for the words with no argument`() = runTest {
        api.enqueue(json(200, NO_WORDS))

        words().readWords()

        assertEquals("GET /api/words", api.takeRequestWithin().methodAndPath())
    }

    @Test
    fun `a meaning is Spanish for a learner helped in Spanish`() = runTest {
        api.enqueue(json(200, answerOf(meaning = "fecha límite")))

        assertEquals(WordSupport.Language.Spanish, meaningLanguageFor(PlayerScaffold.Spanish))
    }

    @Test
    fun `a meaning is English for a learner with no help language`() = runTest {
        api.enqueue(json(200, answerOf(meaning = "the time when a piece of work has to be done")))

        assertEquals(WordSupport.Language.English, meaningLanguageFor(PlayerScaffold.None))
    }

    @Test
    fun `a meaning read while the scaffold is unknown carries no language tag`() = runTest {
        api.enqueue(json(200, answerOf(meaning = "the time when a piece of work has to be done")))

        assertEquals(null, meaningLanguageRead())
    }

    @Test
    fun `answers unreachable when a word to work on is not among the words`() = runTest {
        api.enqueue(json(200, NO_WORDS.replace(""""toWorkOn":[]""", """"toWorkOn":[$DEADLINE_TO_WORK_ON]""")))

        assertEquals(LearnerWordsResult.Unreachable, words().readWords())
    }

    @Test
    fun `answers unreachable when the read fails`() = runTest {
        api.enqueue(MockResponse.Builder().code(500).build())

        assertEquals(LearnerWordsResult.Unreachable, words().readWords())
    }

    @Test
    fun `answers unreachable for a body that is not the learner's words`() = runTest {
        api.enqueue(json(200, """{"words":[]}"""))

        assertEquals(LearnerWordsResult.Unreachable, words().readWords())
    }

    private val deadline: LearnerWords.Word = LearnerWords.Word(
        id = WordId("lesson-68-1"),
        standing = LearnerSnapshot.WordStanding.Recall,
        word = "deadline",
        meaning = LearnerWords.Meaning(text = "fecha límite", language = WordSupport.Language.Spanish),
        sentence = listOf(
            KeepGoingSpan(span = FrameSpan(text = "We're not going to make the ", support = null), isReadWord = false),
            KeepGoingSpan(span = FrameSpan(text = "deadline", support = null), isReadWord = true),
            KeepGoingSpan(span = FrameSpan(text = ".", support = null), isReadWord = false),
        ),
    )

    private val deadlineWords: LearnerWords = LearnerWords(
        words = listOf(deadline),
        toWorkOn = listOf(LearnerWords.WordToWorkOn(word = deadline, missedCount = 4, reviewCount = 6)),
        toWorkOnKeptCount = 2,
        learnedLast = listOf(deadline),
        keptCounts = LearnerWords.KeptCounts(recall = 3, hold = 4, retained = 5),
    )

    private val noWords: LearnerWords = LearnerWords(
        words = emptyList(),
        toWorkOn = emptyList(),
        toWorkOnKeptCount = 0,
        learnedLast = emptyList(),
        keptCounts = LearnerWords.KeptCounts(recall = 0, hold = 0, retained = 0),
    )

    private suspend fun TestScope.meaningLanguageFor(scaffold: PlayerScaffold): WordSupport.Language? {
        val store: TokenStore = signedIn()
        return meaningLanguageRead(store, languagesNaming(scaffold, store))
    }

    private fun languagesNaming(scaffold: PlayerScaffold, store: TokenStore): PlayerLanguages {
        val languages = PlayerLanguages(store, onNamed = {})
        languages.answered(
            languages.sending(),
            LanguageAnswer(
                scaffold = scaffold,
                scaffoldVersion = ScaffoldVersion(1),
                chromePhase = PlayerChromePhase.English,
            ),
        )
        return languages
    }

    private suspend fun TestScope.meaningLanguageRead(
        store: TokenStore = signedIn(),
        languages: PlayerLanguages = PlayerLanguages(store, onNamed = {}),
    ): WordSupport.Language? {
        val answer: LearnerWordsResult = words(store, languages).readWords()
        return (answer as LearnerWordsResult.Read).words.words.single().meaning.language
    }

    private fun TestScope.words(
        store: TokenStore = signedIn(),
        languages: PlayerLanguages = PlayerLanguages(store, onNamed = {}),
    ): LearnerWordsRepository = apiRepositories(
        endpoint = slowMachineEndpoint(api.url("/api/").toString()),
        tokenStore = store,
        languages = languages,
    ).learnerWords

    private companion object {
        const val DEADLINE_TO_WORK_ON: String = """{"wordId":"lesson-68-1","missed":4,"of":6}"""

        const val NO_WORDS: String =
            """{"words":[],"toWorkOn":[],"toWorkOnKeptCount":0,"learnedLast":[],""" +
                """"keptCounts":{"recall":0,"hold":0,"retained":0}}"""

        fun answerOf(meaning: String): String =
            """{"words":[{"wordId":"lesson-68-1","standing":"recall","word":"deadline","meaning":"$meaning",""" +
                """"sentence":[{"text":"We're not going to make the ","isReadWord":false},""" +
                """{"text":"deadline","isReadWord":true},{"text":".","isReadWord":false}]}],""" +
                """"toWorkOn":[$DEADLINE_TO_WORK_ON],"toWorkOnKeptCount":2,"learnedLast":["lesson-68-1"],""" +
                """"keptCounts":{"recall":3,"hold":4,"retained":5}}"""
    }
}
