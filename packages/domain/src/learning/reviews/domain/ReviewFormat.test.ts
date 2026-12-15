import { assert, describe, expect, it } from 'vitest'
import { MemoryCard, type MemoryPlacement } from '#memory/domain/MemoryCard'
import { Instant } from '#time/Instant'
import { reviewFormatOf } from './ReviewFormat'

const enteredAt = Instant.fromEpochMilliseconds(Date.parse('2026-12-14T09:00:00Z'))

const reviewedCard = (placement: MemoryPlacement, stability: number): MemoryCard => {
  const card = MemoryCard.restore({
    ...placement,
    stability,
    difficulty: 2.1043,
    lastReviewAt: Instant.fromEpochMilliseconds(Date.parse('2026-12-16T09:10:00Z')),
    lastRating: 'good',
    enteredAt,
    retainedAt: null,
  })
  assert(card.ok)
  return card.value
}

describe('reviewFormatOf', () => {
  it('asks a card in learning by recognition, whatever its stability', () => {
    expect([
      reviewFormatOf(MemoryCard.entered(enteredAt)),
      reviewFormatOf(reviewedCard({ state: 'learning', step: 1 }, 31)),
    ]).toEqual(['recognition', 'recognition'])
  })

  it('asks a card in review at 7 days of stability or more by its whole sentence', () => {
    expect([
      reviewFormatOf(reviewedCard({ state: 'review', step: null }, 7)),
      reviewFormatOf(reviewedCard({ state: 'review', step: null }, 10.971)),
    ]).toEqual(['sentence', 'sentence'])
  })

  it('asks a card in review under 7 days, or in relearning, by recall', () => {
    expect([
      reviewFormatOf(reviewedCard({ state: 'review', step: null }, 6.9999)),
      reviewFormatOf(reviewedCard({ state: 'relearning', step: 0 }, 7)),
    ]).toEqual(['recall', 'recall'])
  })
})
