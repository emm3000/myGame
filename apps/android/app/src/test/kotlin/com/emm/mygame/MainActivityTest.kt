package com.emm.mygame

import com.emm.mygame.feature.shell.R as ShellR
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {

    @Test
    @Config(qualifiers = "en")
    fun `reads English on an English phone before any player is read`() {
        val activity: MainActivity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

        assertEquals("Review", activity.getString(ShellR.string.shell_navigation_review))
    }

    @Test
    @Config(qualifiers = "es")
    fun `reads Spanish on a Spanish phone before any player is read`() {
        val activity: MainActivity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

        assertEquals("Repaso", activity.getString(ShellR.string.shell_navigation_review))
    }
}
