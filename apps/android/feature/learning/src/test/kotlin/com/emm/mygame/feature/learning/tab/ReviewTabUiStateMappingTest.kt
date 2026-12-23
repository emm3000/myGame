package com.emm.mygame.feature.learning.tab

import org.junit.Assert.assertNull
import org.junit.Test

class ReviewTabUiStateMappingTest {

    @Test
    fun `an answer with no word to work on and none kept back draws no block`() {
        assertNull(learnerWordsOf(keptCount = 0).toWorkOnShown())
    }
}
