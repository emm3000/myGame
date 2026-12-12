package com.emm.mygame.core.projection

import kotlin.time.Instant

enum class StudyReminderLine { Cards, Lesson }

fun studyReminderLineAt(facts: StudyReminderFacts, firedAt: Instant): StudyReminderLine? = when {
    facts.cardsWaitingFrom?.let { waitingFrom: Instant -> waitingFrom <= firedAt } == true -> StudyReminderLine.Cards
    facts.isLessonReady -> StudyReminderLine.Lesson
    else -> null
}
