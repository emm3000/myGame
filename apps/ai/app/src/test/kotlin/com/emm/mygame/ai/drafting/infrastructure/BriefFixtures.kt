package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.Brief
import com.emm.mygame.ai.drafting.domain.LessonId
import com.emm.mygame.ai.drafting.domain.WordId

fun briefNamed(lemma: String, glossEs: String?): Brief = Brief(
    wordId = WordId(lemma),
    lemma = lemma,
    partOfSpeech = "verb",
    glossEs = glossEs,
    definition = "to $lemma something",
    frames = listOf("Can you $lemma it?"),
    fromLessonId = LessonId("home-3"),
    cardWords = listOf("keys", "call"),
    frameWords = listOf("can", "you", "it"),
)

fun briefJson(wordId: String, fromLessonId: String): String = """
    {
      "wordId": "$wordId",
      "lemma": "$wordId",
      "partOfSpeech": "verb",
      "glossEs": "dar",
      "definition": null,
      "frames": ["Can you $wordId me the keys?"],
      "fromLessonId": "$fromLessonId",
      "cardWords": ["keys", "call"],
      "frameWords": ["can", "you", "me", "the"]
    }
""".trimIndent()
