import { describe, expect, it } from 'vitest'
import { Instant } from '#time/Instant'
import { cardReviewedAtEachDue } from '../testing/cardReviewedAtEachDue'
import type { CardWithReviews } from './CardWithReviews'
import { wordsToWorkOnOf } from './wordsToWorkOnOf'

const terms = { misses: 2, wordsPerRead: 10 }

const instantOf = (iso: string): Instant => Instant.fromEpochMilliseconds(Date.parse(iso))

const firstDay = instantOf('2026-12-16T09:00:00Z')

const secondDay = instantOf('2026-12-17T09:00:00Z')

const noneKept: ReadonlySet<string> = new Set()

const missedOnce = ['good', 'good', 'again'] as const

const missedTwice = [...missedOnce, 'good', 'again'] as const

const missedThrice = [...missedTwice, 'again'] as const

const shownWordIdsOf = (cards: ReadonlyArray<CardWithReviews>): ReadonlyArray<string> =>
  wordsToWorkOnOf(cards, noneKept, terms).shown.map(({ wordId }) => wordId)

describe('wordsToWorkOnOf', () => {
  it('of two words shown, the one with two misses in its last six reviews is to work on and the one with one is not', () => {
    const cards = [
      cardReviewedAtEachDue('school', firstDay, missedTwice),
      cardReviewedAtEachDue('work', firstDay, missedOnce),
    ]

    expect(wordsToWorkOnOf(cards, noneKept, terms).shown).toEqual([
      { wordId: 'school', missed: 2, of: 5 },
    ])
  })

  it('lists the most misses first, though fewer misses are more recent', () => {
    const cards = [
      cardReviewedAtEachDue('school', secondDay, missedTwice),
      cardReviewedAtEachDue('work', firstDay, missedThrice),
    ]

    expect(shownWordIdsOf(cards)).toEqual(['work', 'school'])
  })

  it('lists the latest miss first among words missed as often', () => {
    const cards = [
      cardReviewedAtEachDue('school', firstDay, missedTwice),
      cardReviewedAtEachDue('work', secondDay, missedTwice),
    ]

    expect(shownWordIdsOf(cards)).toEqual(['work', 'school'])
  })

  it('lists words missed as often and at the same instant by their id', () => {
    const cards = [
      cardReviewedAtEachDue('work', firstDay, missedTwice),
      cardReviewedAtEachDue('school', firstDay, missedTwice),
    ]

    expect(shownWordIdsOf(cards)).toEqual(['school', 'work'])
  })

  it('takes ten words at most, counted after the kept ones leave', () => {
    const wordIds = Array.from({ length: 13 }, (_, index) => `word-${index + 10}`)
    const cards = wordIds.map((wordId) => cardReviewedAtEachDue(wordId, firstDay, missedTwice))

    const toWorkOn = wordsToWorkOnOf(cards, new Set(['word-10', 'word-11']), terms)

    expect(toWorkOn.shown.map(({ wordId }) => wordId)).toEqual(wordIds.slice(2, 12))
  })

  it('counts the kept words to work on, and no kept word missed once', () => {
    const cards = [
      cardReviewedAtEachDue('school', firstDay, missedTwice),
      cardReviewedAtEachDue('work', firstDay, missedOnce),
      cardReviewedAtEachDue('money', firstDay, missedTwice),
    ]

    expect(wordsToWorkOnOf(cards, new Set(['school', 'work']), terms).keptCount).toBe(1)
  })
})
