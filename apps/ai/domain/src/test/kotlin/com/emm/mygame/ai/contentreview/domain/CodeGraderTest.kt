package com.emm.mygame.ai.contentreview.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CodeGraderTest {
    @Test
    fun `an answer matches when its verdict equals the example's label`() {
        val labelledGapFit: Example = example(id = "home-1", label = Verdict.GapFit)

        assertEquals(Grade.Match, labelledGapFit.grade(answerOf(Verdict.GapFit)))
    }

    @Test
    fun `an answer whose verdict differs from the label misses and names its verdict`() {
        val labelledGapFit: Example = example(id = "home-1", label = Verdict.GapFit)

        assertEquals(Grade.Miss(Verdict.Ok), labelledGapFit.grade(answerOf(Verdict.Ok)))
    }

    @Test
    fun `a failed answer is unanswered, never a match even when the label is ok`() {
        val labelledOk: Example = example(id = "home-1", label = Verdict.Ok)

        assertEquals(Grade.Unanswered, labelledOk.grade(unreachable()))
    }
}
