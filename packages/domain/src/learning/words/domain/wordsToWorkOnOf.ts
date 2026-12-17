import { compareWordIds } from '../../domain/compareWordIds'
import type { WordId } from '../../domain/Lesson'
import type { CardWithReviews, LoggedRating } from './CardWithReviews'
import type { WordsToWorkOnTerms } from './WordsToWorkOnTerms'

export type WordToWorkOn = {
  readonly wordId: WordId
  readonly missed: number
  readonly of: number
}

export type WordsToWorkOn = {
  readonly shown: ReadonlyArray<WordToWorkOn>
  readonly keptCount: number
}

const missesOf = ({ latestReviews }: CardWithReviews): ReadonlyArray<LoggedRating> =>
  latestReviews.filter(({ rating }) => rating === 'again')

type MissedCard = {
  readonly card: CardWithReviews
  readonly misses: ReadonlyArray<LoggedRating>
}

const latestMissOf = ({ misses }: MissedCard): number =>
  Math.max(...misses.map(({ reviewedAt }) => reviewedAt.epochMilliseconds))

const byMisses = (left: MissedCard, right: MissedCard): number =>
  right.misses.length - left.misses.length ||
  latestMissOf(right) - latestMissOf(left) ||
  compareWordIds(left.card.wordId, right.card.wordId)

export const wordsToWorkOnOf = (
  cards: ReadonlyArray<CardWithReviews>,
  kept: ReadonlySet<WordId>,
  terms: Omit<WordsToWorkOnTerms, 'lastReviews'>,
): WordsToWorkOn => {
  const missed = cards
    .map((card) => ({ card, misses: missesOf(card) }))
    .filter(({ misses }) => misses.length >= terms.misses)
    .sort(byMisses)
  const shown = missed.filter(({ card }) => !kept.has(card.wordId))
  return {
    shown: shown.slice(0, terms.wordsPerRead).map(({ card, misses }) => ({
      wordId: card.wordId,
      missed: misses.length,
      of: card.latestReviews.length,
    })),
    keptCount: missed.length - shown.length,
  }
}
