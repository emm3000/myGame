package com.emm.mygame.ai.call.domain

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CallPhraseTest {
    @Test
    fun `a phrase is said when the words of one of its forms come side by side`() {
        assertTrue(runOut.isSaidIn("Sorry, we RAN OUT of time."))
        assertFalse(runOut.isSaidIn("Out we run."))
    }

    @Test
    fun `a phrase that may stand apart is said with one to three words between and not with four`() {
        assertTrue(workOut.isSaidIn("We'll work it out."))
        assertTrue(workOut.isSaidIn("We'll work the login thing out."))
        assertFalse(workOut.isSaidIn("We'll work the whole login thing out."))
    }

    @Test
    fun `a phrase that may not stand apart is not said with a word between`() {
        assertFalse(runOut.isSaidIn("I'll run it out."))
    }

    @Test
    fun `punctuation between the words of a phrase leaves it unsaid`() {
        assertFalse(workOut.isSaidIn("I work, get out."))
        assertFalse(runOut.isSaidIn("Run, out."))
    }

    @Test
    fun `a word that only starts like a form's is not the form`() {
        assertFalse(workOut.isSaidIn("The workers outside are loud."))
    }
}
