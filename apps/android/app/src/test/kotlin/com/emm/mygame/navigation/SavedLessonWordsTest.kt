package com.emm.mygame.navigation

import android.os.Bundle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.LessonId
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SavedLessonWordsTest {

    private val backStacks = SavedBackStackSerializer(Destination.Today)

    private val onTheWords: List<NavKey> =
        listOf(Destination.Today, Destination.LessonWords(LessonId("lesson-1")))

    @Test
    fun `restores a lesson saved with the lessons walked before it`() {
        val saved: Bundle = encodeToSavedState(backStacks, NavBackStack(*onTheWords.toTypedArray()))
        val walkedCount: Int = saved.puttingWalked()

        val restored: NavBackStack<NavKey> = decodeFromSavedState(backStacks, saved)

        assertEquals(1 to onTheWords, walkedCount to restored.toList())
    }
}

@Suppress("DEPRECATION")
private fun Any?.puttingWalked(): Int = when (this) {
    is Bundle -> {
        val nested: Int = keySet().toList().sumOf { key: String -> get(key).puttingWalked() }
        if (containsKey("lesson")) putStringArrayList("walked", arrayListOf("lesson-9"))
        nested + if (containsKey("lesson")) 1 else 0
    }
    is List<*> -> sumOf { value: Any? -> value.puttingWalked() }
    else -> 0
}
