package com.emm.mygame.core.projection

import java.time.LocalTime
import java.time.ZoneId
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StudyReminderTest {

    private val sevenPm: LocalTime = LocalTime.of(19, 0)

    private val utcMinusFive: ZoneId = ZoneId.of("-05:00")

    private val readAfterReview: Instant = Instant.parse("2026-11-12T09:10:00Z")

    private val nextCardDueAt: Instant = Instant.parse("2026-11-23T09:10:00Z")

    private val morning: Instant = Instant.parse("2026-11-12T14:00:00Z")

    @Test
    fun `schedules no reminder when no fact is set`() {
        val reminder: Instant? = studyReminderAt(StudyReminderFacts(), sevenPm, utcMinusFive, now = readAfterReview)

        assertNull(reminder)
    }

    @Test
    fun `reminds at the first chosen time after the next due instant`() {
        val facts: StudyReminderFacts = StudyReminderFacts(cardsWaitingFrom = nextCardDueAt)

        val reminder: Instant? = studyReminderAt(facts, sevenPm, utcMinusFive, now = readAfterReview)

        assertEquals(Instant.parse("2026-11-24T00:00:00Z"), reminder)
    }

    @Test
    fun `reminds this evening when a lesson is ready though the next card is due in 9 days`() {
        val facts: StudyReminderFacts = StudyReminderFacts(
            cardsWaitingFrom = Instant.parse("2026-11-21T14:00:00Z"),
            isLessonReady = true,
        )

        val reminder: Instant? = studyReminderAt(facts, sevenPm, utcMinusFive, now = morning)

        assertEquals(Instant.parse("2026-11-13T00:00:00Z"), reminder)
    }

    @Test
    fun `a cards answer holding a due card waits from its read instant`() {
        val facts: StudyReminderFacts = StudyReminderFacts().afterCardsAnswer(
            readAt = morning,
            hasDueCard = true,
            nextDueAt = Instant.parse("2026-11-21T14:00:00Z"),
        )

        assertEquals(morning, facts.cardsWaitingFrom)
    }

    @Test
    fun `a cards answer with nothing due waits from its next due instant`() {
        val twoDaysLater: Instant = Instant.parse("2026-11-14T14:00:00Z")

        val facts: StudyReminderFacts = StudyReminderFacts().afterCardsAnswer(
            readAt = morning,
            hasDueCard = false,
            nextDueAt = twoDaysLater,
        )

        assertEquals(twoDaysLater, facts.cardsWaitingFrom)
    }

    @Test
    fun `posts the cards line when the words wait from the firing instant`() {
        val firedAt: Instant = Instant.parse("2026-11-13T00:00:00Z")
        val facts: StudyReminderFacts = StudyReminderFacts(cardsWaitingFrom = firedAt, isLessonReady = true)

        assertEquals(StudyReminderLine.Cards, studyReminderLineAt(facts, firedAt))
    }

    @Test
    fun `after a firing the next reminder is the chosen time a day later`() {
        val facts: StudyReminderFacts = StudyReminderFacts(cardsWaitingFrom = nextCardDueAt)
        val firedAt: Instant = Instant.parse("2026-11-24T00:00:00Z")

        val reminder: Instant? = studyReminderAt(facts, sevenPm, utcMinusFive, now = firedAt)

        assertEquals(Instant.parse("2026-11-25T00:00:00Z"), reminder)
    }

    @Test
    fun `keeps the chosen local time across the day the clocks go back`() {
        val newYork: ZoneId = ZoneId.of("America/New_York")
        val facts: StudyReminderFacts = StudyReminderFacts(cardsWaitingFrom = Instant.parse("2026-10-30T12:00:00Z"))
        val firedBeforeTheClocksGoBack: Instant = Instant.parse("2026-10-31T23:00:00Z")

        val reminder: Instant? = studyReminderAt(facts, sevenPm, newYork, now = firedBeforeTheClocksGoBack)

        assertEquals(Instant.parse("2026-11-02T00:00:00Z"), reminder)
    }

    @Test
    fun `a learning step due just after the chosen time waits for the next day's reminder`() {
        val readBeforeSevenPm: Instant = Instant.parse("2026-11-12T23:55:00Z")
        val facts: StudyReminderFacts = StudyReminderFacts().afterCardsAnswer(
            readAt = readBeforeSevenPm,
            hasDueCard = false,
            nextDueAt = Instant.parse("2026-11-13T00:05:00Z"),
        )

        val reminder: Instant? = studyReminderAt(facts, sevenPm, utcMinusFive, now = readBeforeSevenPm)

        assertEquals(Instant.parse("2026-11-14T00:00:00Z"), reminder)
    }

    @Test
    fun `posts the lesson line while the next card is due after the firing`() {
        val firedAt: Instant = Instant.parse("2026-11-13T00:00:00Z")
        val cardsDueAfterFiring: StudyReminderFacts =
            StudyReminderFacts(cardsWaitingFrom = Instant.parse("2026-11-13T00:01:00Z"), isLessonReady = true)

        assertEquals(StudyReminderLine.Lesson, studyReminderLineAt(cardsDueAfterFiring, firedAt))
    }
}
