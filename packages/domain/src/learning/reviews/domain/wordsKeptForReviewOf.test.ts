import { assert, describe, expect, it } from 'vitest'
import { MemoryCard, type StoredMemoryCard } from '#memory/domain/MemoryCard'
import { defaultMemoryTerms } from '#memory/domain/MemoryTerms'
import { Instant } from '#time/Instant'
import type { HeldCard } from '../../domain/HeldCard'
import { wordsKeptForReviewOf } from './wordsKeptForReviewOf'

const EIGHT_HOURS_IN_SECONDS = 28_800

const instantOf = (iso: string): Instant => Instant.fromEpochMilliseconds(Date.parse(iso))

const enteredAt = instantOf('2026-12-16T09:00:00Z')

const unreviewedSchool: HeldCard = { wordId: 'school', card: MemoryCard.entered(enteredAt) }

const restoredSchool = (stored: StoredMemoryCard): HeldCard => {
  const card = MemoryCard.restore(stored)
  assert(card.ok)
  return { wordId: 'school', card: card.value }
}

const schoolDueOnThe19thAt0920 = restoredSchool({
  state: 'review',
  step: null,
  stability: 0.6598,
  difficulty: 6.4,
  lastReviewAt: instantOf('2026-12-18T09:20:00Z'),
  lastRating: 'good',
  enteredAt,
  retainedAt: null,
})

const missedSchoolDueOnThe18thAt0920 = restoredSchool({
  state: 'relearning',
  step: 0,
  stability: 0.6077,
  difficulty: 6.4,
  lastReviewAt: instantOf('2026-12-18T09:10:00Z'),
  lastRating: 'again',
  enteredAt,
  retainedAt: null,
})

const isKeptAt = (held: HeldCard, iso: string): boolean => {
  const kept = wordsKeptForReviewOf([held], instantOf(iso), {
    memory: defaultMemoryTerms,
    keptSecondsBeforeDue: EIGHT_HOURS_IN_SECONDS,
  })
  assert(kept.ok)
  return kept.value.has(held.wordId)
}

describe('wordsKeptForReviewOf', () => {
  it('shows a word never reviewed', () => {
    expect(isKeptAt(unreviewedSchool, '2026-12-18T09:00:00Z')).toBe(false)
  })

  it('shows a word exactly 8 hours from its review', () => {
    expect(isKeptAt(schoolDueOnThe19thAt0920, '2026-12-19T01:20:00Z')).toBe(false)
  })

  it('keeps a word a second nearer than 8 hours to its review', () => {
    expect(isKeptAt(schoolDueOnThe19thAt0920, '2026-12-19T01:20:01Z')).toBe(true)
  })

  it('shows a word missed at its last review a second before it is due', () => {
    expect(isKeptAt(missedSchoolDueOnThe18thAt0920, '2026-12-18T09:19:59Z')).toBe(false)
  })

  it('keeps a word missed at its last review once it is due', () => {
    expect(isKeptAt(missedSchoolDueOnThe18thAt0920, '2026-12-18T09:20:00Z')).toBe(true)
  })
})
