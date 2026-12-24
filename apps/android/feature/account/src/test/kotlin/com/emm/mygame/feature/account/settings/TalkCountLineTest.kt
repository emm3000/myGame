package com.emm.mygame.feature.account.settings

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.talk.TalkLog
import com.emm.mygame.core.model.learning.talk.TalkPeriod
import com.emm.mygame.core.model.learning.talk.talkPeriodOf
import java.time.ZoneId
import kotlin.time.Instant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class TalkCountLineTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val lima: ZoneId = ZoneId.of("America/Lima")

    private val start: Instant = Instant.parse("2026-12-28T23:50:00-05:00")

    private val fiveInside: List<String> = listOf(
        "2026-12-28T23:55:00-05:00",
        "2027-01-02T09:00:00-05:00",
        "2027-01-10T09:00:00-05:00",
        "2027-01-10T19:00:00-05:00",
        "2027-01-19T09:00:00-05:00",
    )

    private fun draw(finishedAt: List<String>) {
        val log = TalkLog(periodStartedAt = start, finishedAt = finishedAt.map(Instant::parse))
        val period: TalkPeriod = checkNotNull(talkPeriodOf(log, lima))
        composeRule.setContent {
            MyGameTheme { TalkCountLine(period) }
        }
    }

    private fun assertOnlyLine(line: String) {
        composeRule.onAllNodes(hasText("", substring = true)).assertCountEquals(1)
        composeRule.onNode(hasText(line)).assertExists()
    }

    @Test
    fun `the line says the period, the count and the day of the last talk inside it`() {
        draw(fiveInside)

        assertOnlyLine("Charlas terminadas del 28 dic al 26 ene: 5. La última: 19 ene.")
    }

    @Test
    @Config(qualifiers = "en")
    fun `the line is in English for a learner with no help language`() {
        draw(fiveInside)

        assertOnlyLine("Talks finished from Dec 28 to Jan 26: 5. The last one: Jan 19.")
    }

    @Test
    fun `with none it ends at the 0`() {
        draw(finishedAt = emptyList())

        assertOnlyLine("Charlas terminadas del 28 dic al 26 ene: 0.")
    }

    @Test
    fun `after the last day it no longer changes`() {
        draw(fiveInside + listOf("2027-01-27T00:00:00-05:00", "2027-03-01T09:00:00-05:00"))

        assertOnlyLine("Charlas terminadas del 28 dic al 26 ene: 5. La última: 19 ene.")
    }
}
