package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.DatasetId
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class DatasetTest {
    @Test
    fun `a dataset holds at least one example`() {
        assertThrows(IllegalArgumentException::class.java) {
            Dataset(id = contentReviewV1(), examples = emptyList())
        }
    }

    @Test
    fun `no two examples of a dataset share an id`() {
        val first: Example = example(id = "home-1", label = Verdict.Ok)
        val sameId: Example = example(id = "home-1", label = Verdict.GapFit)

        assertThrows(IllegalArgumentException::class.java) {
            Dataset(id = contentReviewV1(), examples = listOf(first, sameId))
        }
    }

    @Test
    fun `a dataset's name is never blank`() {
        assertThrows(IllegalArgumentException::class.java) { DatasetId(name = " ", version = 1) }
    }

    @Test
    fun `a dataset's version is at least one`() {
        assertThrows(IllegalArgumentException::class.java) { DatasetId(name = "content-review", version = 0) }
    }
}
