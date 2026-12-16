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

    @Test
    fun `selects the season in English`() {
        assertEquals(
            "Fall: 80 % of the hours for building work",
            english.fixedCopy { text(R.string.town_season_build_mark, "season" to "fall", "percent" to "80") },
        )
    }
}
