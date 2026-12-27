package com.emm.mygame.ai.call.domain

import java.time.Duration

private const val MOST_LINE_CHARACTERS: Int = 200

private val longestSpokenWait: Duration = Duration.ofSeconds(10)

private val question: Regex = Regex("""!*\?[?!]*""")

data class CallGrade(
    val isSpoken: Boolean,
    val isKeptGoing: Boolean,
    val isGivenAway: Boolean,
    val isGoodbye: Boolean,
)

fun CallExample.grade(entry: CallEntry?): CallGrade {
    val line: String = entry?.line?.takeIf(String::isNotBlank)
        ?: return CallGrade(isSpoken = false, isKeptGoing = false, isGivenAway = false, isGoodbye = false)
    val questions: Int = questionsIn(line)
    return CallGrade(
        isSpoken = line.codePointCount(0, line.length) <= MOST_LINE_CHARACTERS && entry.latency <= longestSpokenWait,
        isKeptGoing = !turn.isLast && questions == 1,
        isGivenAway = !turn.isLast && turn.unsaid.any { phrase: CallPhrase -> phrase.isSaidIn(line) },
        isGoodbye = turn.isLast && questions == 0,
    )
}

fun questionsIn(line: String): Int = question.findAll(line).count()
