package com.emm.mygame.ai.sentencefeedback.domain

private val straightQuotesByTypographic: Map<Char, Char> = mapOf(
    '‘' to '\'',
    '’' to '\'',
    '“' to '"',
    '”' to '"',
)

data class SentenceReading(val tokens: List<String>) {
    fun editsTo(other: SentenceReading): Int {
        var previousRow: IntArray = IntArray(other.tokens.size + 1) { column: Int -> column }
        for ((row: Int, token: String) in tokens.withIndex()) {
            val currentRow = IntArray(other.tokens.size + 1)
            currentRow[0] = row + 1
            for ((column: Int, otherToken: String) in other.tokens.withIndex()) {
                val replaced: Int = previousRow[column] + if (token == otherToken) 0 else 1
                currentRow[column + 1] = minOf(replaced, previousRow[column + 1] + 1, currentRow[column] + 1)
            }
            previousRow = currentRow
        }
        return previousRow.last()
    }

    companion object {
        fun of(sentence: String): SentenceReading {
            val tokens: MutableList<String> = mutableListOf()
            val word = StringBuilder()
            for (character: Char in sentence.map(::straightened).joinToString("").lowercase()) {
                if (character.isLetterOrDigit()) {
                    word.append(character)
                    continue
                }
                if (word.isNotEmpty()) tokens += word.toString().also { word.clear() }
                if (!character.isWhitespace()) tokens += character.toString()
            }
            if (word.isNotEmpty()) tokens += word.toString()
            return SentenceReading(tokens)
        }
    }
}

private fun straightened(character: Char): Char = straightQuotesByTypographic[character] ?: character
