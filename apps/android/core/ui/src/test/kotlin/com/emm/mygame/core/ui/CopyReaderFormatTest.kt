package com.emm.mygame.core.ui

import com.emm.mygame.core.designsystem.text.MyGameLabel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
class CopyReaderFormatTest {

    private val midnight: LocalDateTime = LocalDateTime.of(2026, 11, 8, 0, 0)

    private val noon: LocalDateTime = LocalDateTime.of(2026, 11, 8, 12, 0)

    private val morning: LocalDateTime = LocalDateTime.of(2026, 11, 8, 9, 5)

    private val afternoon: LocalDateTime = LocalDateTime.of(2026, 11, 8, 15, 5)

    private val oneInTheMorning: LocalDateTime = LocalDateTime.of(2026, 11, 8, 1, 5)

    private val fiveAfterNoon: LocalDateTime = LocalDateTime.of(2026, 11, 8, 12, 5)

    private val oneInTheAfternoon: LocalDateTime = LocalDateTime.of(2026, 11, 8, 13, 5)

    private val twoInTheAfternoon: LocalDateTime = LocalDateTime.of(2026, 11, 8, 14, 5)

    private fun copyIn(scaffold: ScaffoldLanguage, phase: ChromePhase): PlayerCopy =
        PlayerCopy(RuntimeEnvironment.getApplication(), CopyLanguage(scaffold, phase))

    private val english: PlayerCopy = copyIn(ScaffoldLanguage.None, ChromePhase.Scaffold)

    private val spanish: PlayerCopy = copyIn(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)

    private val both: PlayerCopy = copyIn(ScaffoldLanguage.Spanish, ChromePhase.Both)

    private val englishPhase: PlayerCopy = copyIn(ScaffoldLanguage.Spanish, ChromePhase.English)

    private fun inEnglish(line: CopyReader.() -> String): String = english.fixedCopy(line)

    private fun inSpanish(line: CopyReader.() -> String): String = spanish.fixedCopy(line)

    @Test
    fun `writes midnight as 12 AM on the American clock`() {
        assertEquals("12:00\u202FAM", inEnglish { timeOf(midnight) })
    }

    @Test
    fun `writes noon as 12 PM on the American clock`() {
        assertEquals("12:00\u202FPM", inEnglish { timeOf(noon) })
    }

    @Test
    fun `writes an afternoon hour on the twelve-hour American clock`() {
        assertEquals("3:05\u202FPM", inEnglish { timeOf(afternoon) })
    }

    @Test
    fun `writes a morning hour without a leading zero on the American clock`() {
        assertEquals("9:05\u202FAM", inEnglish { timeOf(morning) })
    }

    @Test
    fun `writes midnight as 00 00 on the Spanish clock`() {
        assertEquals("00:00", inSpanish { timeOf(midnight) })
    }

    @Test
    fun `writes noon as 12 00 on the Spanish clock`() {
        assertEquals("12:00", inSpanish { timeOf(noon) })
    }

    @Test
    fun `writes an afternoon hour on the twenty-four-hour Spanish clock`() {
        assertEquals("15:05", inSpanish { timeOf(afternoon) })
    }

    @Test
    fun `writes a morning hour with two digits on the Spanish clock`() {
        assertEquals("09:05", inSpanish { timeOf(morning) })
    }

    @Test
    fun `answers one for an hour the American clock shows as 1`() {
        assertEquals("one", inEnglish { hourKeyOf(oneInTheAfternoon) })
    }

    @Test
    fun `answers one for an hour the Spanish clock shows as 01`() {
        assertEquals("one", inSpanish { hourKeyOf(oneInTheMorning) })
    }

    @Test
    fun `answers other for an hour the American clock shows as 2`() {
        assertEquals("other", inEnglish { hourKeyOf(twoInTheAfternoon) })
    }

    @Test
    fun `answers other for an hour the American clock shows as 12`() {
        assertEquals("other", inEnglish { hourKeyOf(fiveAfterNoon) })
    }

    @Test
    fun `answers other for an hour the Spanish clock shows as 13`() {
        assertEquals("other", inSpanish { hourKeyOf(oneInTheAfternoon) })
    }

    @Test
    fun `writes the day as the month then the day in English`() {
        assertEquals("Nov 8", inEnglish { dayOf(noon) })
    }

    @Test
    fun `writes the day as the day then the lowercase month in Spanish`() {
        assertEquals("8 nov", inSpanish { dayOf(noon) })
    }

    @Test
    fun `lists one item as itself in English`() {
        assertEquals("food", inEnglish { listPhraseOf(listOf("food")) })
    }

    @Test
    fun `joins two items with and in English`() {
        assertEquals("food and power", inEnglish { listPhraseOf(listOf("food", "power")) })
    }

    @Test
    fun `joins three items with a serial comma in English`() {
        assertEquals("food, power, and money", inEnglish { listPhraseOf(listOf("food", "power", "money")) })
    }

    @Test
    fun `lists one item as itself in Spanish`() {
        assertEquals("comida", inSpanish { listPhraseOf(listOf("comida")) })
    }

    @Test
    fun `joins two items with y in Spanish`() {
        assertEquals("comida y energía", inSpanish { listPhraseOf(listOf("comida", "energía")) })
    }

    @Test
    fun `joins three items with no comma before y in Spanish`() {
        assertEquals(
            "comida, energía y dinero",
            inSpanish { listPhraseOf(listOf("comida", "energía", "dinero")) },
        )
    }

    @Test
    fun `writes each line of the both phase on its own language's clock`() {
        assertEquals(
            MyGameLabel(text = "3:05\u202FPM", translation = "15:05"),
            both.chrome { timeOf(afternoon) },
        )
    }

    @Test
    fun `writes each line of the both phase with its own language's day`() {
        assertEquals(MyGameLabel(text = "Nov 8", translation = "8 nov"), both.chrome { dayOf(noon) })
    }

    @Test
    fun `joins each line of the both phase with its own language's list`() {
        assertEquals(
            MyGameLabel(text = "a, b, and c", translation = "a, b y c"),
            both.chrome { listPhraseOf(listOf("a", "b", "c")) },
        )
    }

    @Test
    fun `writes the english phase on the American clock for a Spanish scaffold`() {
        assertEquals(MyGameLabel(text = "12:00\u202FAM", translation = null), englishPhase.chrome { timeOf(midnight) })
    }

    @Test
    fun `keeps the Spanish clock for a fixed line in the english phase`() {
        assertEquals("00:00", englishPhase.fixedCopy { timeOf(midnight) })
    }

    @Test
    fun `writes a day of another year with a comma before the year in English`() {
        assertEquals("Nov 8, 2026", inEnglish { dayWithYearOf(noon) })
    }

    @Test
    fun `writes a day of another year with the year after the month in Spanish`() {
        assertEquals("8 nov 2026", inSpanish { dayWithYearOf(noon) })
    }

    @Test
    fun `picks the one-worker plural in English`() {
        assertEquals(
            "You hired 1 worker.",
            inEnglish { text(R.string.ui_news_hiring_delivered_worker, "count" to 1) },
        )
    }

    @Test
    fun `picks the many-trucks plural without grouping in English`() {
        assertEquals(
            "You hired 10000 trucks.",
            inEnglish { text(R.string.ui_news_hiring_delivered_truck, "count" to 10000) },
        )
    }

    @Test
    fun `groups a number argument with the American separator in English`() {
        assertEquals(
            "You stopped hiring workers: 2 of 12,000 came.",
            inEnglish { text(R.string.ui_news_hiring_stopped_worker, "delivered" to 2, "count" to 12000) },
        )
    }

    @Test
    fun `groups a number argument with the Spanish separator in Spanish`() {
        assertEquals(
            "Paraste la contratación de trabajadores: llegaron 2 de 12.000.",
            inSpanish { text(R.string.ui_news_hiring_stopped_worker, "delivered" to 2, "count" to 12000) },
        )
    }

    @Test
    fun `keeps a number passed as text ungrouped in either language`() {
        val line: CopyReader.() -> String = {
            text(R.string.ui_news_hiring_stopped_worker, "delivered" to 2, "count" to 12000.toString())
        }

        assertEquals(
            listOf(
                "You stopped hiring workers: 2 of 12000 came.",
                "Paraste la contratación de trabajadores: llegaron 2 de 12000.",
            ),
            listOf(inEnglish(line), inSpanish(line)),
        )
    }

    @Test
    fun `writes each line of the both phase in its own language with its arguments`() {
        assertEquals(
            MyGameLabel(text = "You hired 3 trucks.", translation = "Contrataste 3 camiones."),
            both.chrome(R.string.ui_news_hiring_delivered_truck, "count" to 3),
        )
    }
}
