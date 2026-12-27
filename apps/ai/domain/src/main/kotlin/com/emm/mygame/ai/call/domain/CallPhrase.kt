package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.reading.SentenceReading

private const val MOST_WORDS_BETWEEN: Int = 3

data class CallPhrase(val text: String, val forms: List<String>, val mayStandApart: Boolean) {
    init {
        require(text.isNotBlank()) { "A call phrase is never blank" }
        require(forms.isNotEmpty() && forms.none(String::isBlank)) { "A call phrase holds its forms: $text" }
    }

    fun isSaidIn(spoken: String): Boolean {
        val tokens: List<String> = SentenceReading.of(spoken).tokens
        val mostBetween: Int = if (mayStandApart) MOST_WORDS_BETWEEN else 0
        return forms.any { form: String ->
            val words: List<String> = SentenceReading.of(form).tokens
            tokens.indices.any { start: Int -> tokens.drop(start).beginWith(words, mostBetween) }
        }
    }
}

private fun List<String>.beginWith(words: List<String>, mostBetween: Int): Boolean {
    if (firstOrNull() != words.first()) return false
    if (words.size == 1) return true
    val after: List<String> = drop(1)
    val wordsAfter: Int = after.takeWhile(::isWord).size
    return (0..minOf(mostBetween, wordsAfter)).any { between: Int ->
        after.drop(between).beginWith(words.drop(1), mostBetween)
    }
}

private fun isWord(token: String): Boolean = token.first().isLetterOrDigit()
