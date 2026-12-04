package com.emm.mygame.ai.drafting.infrastructure

fun gatePassedJson(wordId: String, fromLessonId: String, frame: String): String = """
    {
      "draft": { "wordId": "$wordId", "fromLessonId": "$fromLessonId", "frame": "$frame" },
      "row": {
        "wordId": "$wordId",
        "word": "$wordId",
        "frame": "$frame",
        "glossEs": null,
        "definition": "a word to judge",
        "anchorFrame": "This is the anchor.",
        "filledGaps": ["one filled gap"]
      }
    }
""".trimIndent()

fun gateFailedJson(wordId: String, fromLessonId: String, frame: String, vararg failures: String): String = """
    {
      "draft": { "wordId": "$wordId", "fromLessonId": "$fromLessonId", "frame": "$frame" },
      "failures": [${failures.joinToString(", ") { failure -> "\"$failure\"" }}]
    }
""".trimIndent()

fun gatedDraftsJson(vararg elements: String): String = elements.joinToString(",\n", prefix = "[\n", postfix = "\n]")
