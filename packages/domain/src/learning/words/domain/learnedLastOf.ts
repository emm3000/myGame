import type { Instant } from '#time/Instant'
import { compareWordIds } from '../../domain/compareWordIds'
import type { HeldCard } from '../../domain/HeldCard'
import type { WordId } from '../../domain/Lesson'
import { isWordRetained } from '../../retention/domain/isWordRetained'

const LEARNED_LAST_WORDS = 2

type LearnedWord = {
  readonly wordId: WordId
  readonly provedAt: Instant
}

const byLatestProof = (left: LearnedWord, right: LearnedWord): number =>
  right.provedAt.epochMilliseconds - left.provedAt.epochMilliseconds ||
  compareWordIds(left.wordId, right.wordId)

export const learnedLastOf = (shown: ReadonlyArray<HeldCard>): ReadonlyArray<WordId> =>
  shown
    .flatMap((held) => {
      const { retainedAt } = held.card.stored
      const isLearned = retainedAt !== null && isWordRetained(held)
      return isLearned ? [{ wordId: held.wordId, provedAt: retainedAt }] : []
    })
    .sort(byLatestProof)
    .slice(0, LEARNED_LAST_WORDS)
    .map(({ wordId }) => wordId)
