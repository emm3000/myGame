package com.emm.mygame.ai.contentreview.domain

import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class DatasetTest {
    @Test
    fun `a dataset holds at least one example`() {
        assertThrows(IllegalArgumentException::class.java) {
            Dataset(name = "content-review", version = 1, examples = emptyList())
        }
    }

    @Test
    fun `no two examples of a dataset share an id`() {
        val first: Example = example(id = "home-1", label = Verdict.Ok)
        val sameId: Example = example(id = "home-1", label = Verdict.GapFit)

        assertThrows(IllegalArgumentException::class.java) {
            Dataset(name = "content-review", version = 1, examples = listOf(first, sameId))
        }
    }
}
