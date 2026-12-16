package com.emm.mygame.feature.town

import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.ScaffoldLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class TownCopyFormatTest {

    private val english: PlayerCopy = PlayerCopy(
        RuntimeEnvironment.getApplication(),
        CopyLanguage(ScaffoldLanguage.None, ChromePhase.Scaffold),
    )

    private val spanish: PlayerCopy = PlayerCopy(
        RuntimeEnvironment.getApplication(),
        CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold),
    )

    @Test
    fun `selects the season in English`() {
        assertEquals(
            "Fall: 80 % of the hours for building work",
            english.fixedCopy { text(R.string.town_season_build_mark, "season" to "fall", "percent" to "80") },
        )
    }

    @Test
    fun `picks the one-day plural in English`() {
        assertEquals("1 day", english.fixedCopy { text(R.string.town_season_days, "days" to 1) })
    }

    @Test
    fun `picks the many-days plural without grouping in English`() {
        assertEquals("10000 days", english.fixedCopy { text(R.string.town_season_days, "days" to 10000) })
    }

    @Test
    fun `picks the one-day plural in Spanish`() {
        assertEquals("1 día", spanish.fixedCopy { text(R.string.town_season_days, "days" to 1) })
    }

    @Test
    fun `picks the many-days plural without grouping in Spanish`() {
        assertEquals("10000 días", spanish.fixedCopy { text(R.string.town_season_days, "days" to 10000) })
    }
}
