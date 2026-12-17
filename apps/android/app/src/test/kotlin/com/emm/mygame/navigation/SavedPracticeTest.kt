package com.emm.mygame.navigation

import android.os.Bundle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.WordId
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SavedPracticeTest {

    private val backStacks = SavedBackStackSerializer(Destination.Home)

    private fun restored(vararg saved: NavKey): List<NavKey> {
        val state: Bundle = encodeToSavedState(backStacks, NavBackStack(*saved))
        return decodeFromSavedState(backStacks, state).toList()
    }

    @Test
    fun `restores Review's practice above the tab that opened it`() {
        val practicing: Array<NavKey> = arrayOf(Destination.Home, Destination.ReviewTab, Destination.Practice)

        assertEquals(practicing.toList(), restored(*practicing))
    }

    @Test
    fun `restores the practice of the missed words with the words it was opened on`() {
        val missed = Destination.PracticeMissed(listOf(WordId("lesson-1-2"), WordId("lesson-1-1")))
        val practicing: Array<NavKey> = arrayOf(Destination.Home, Destination.Review, missed)

        assertEquals(practicing.toList(), restored(*practicing))
    }
}
