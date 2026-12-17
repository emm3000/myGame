import type { PlayerId } from '#player/PlayerId'
import { err, ok } from '#Result'
import { compareWordIds } from '../../domain/compareWordIds'
import type { LearnerWordsReader, StoredLearnerWords } from '../domain/LearnerWordsReader'

export type OwnedWords = StoredLearnerWords & {
  readonly playerId: PlayerId
}

export const inMemoryLearnerWords = (players: ReadonlyArray<OwnedWords>): LearnerWordsReader => ({
  storedWordsOf: async (playerId, lastReviews) => {
    const owned = players.find((player) => player.playerId === playerId)
    if (owned === undefined) {
      return err({ kind: 'AccountNotFound', playerId })
    }
    return ok({
      scaffold: owned.scaffold,
      cards: owned.cards
        .map(({ latestReviews, ...held }) => ({
          ...held,
          latestReviews: latestReviews.slice(0, lastReviews),
        }))
        .sort((left, right) => compareWordIds(left.wordId, right.wordId)),
    })
  },
})
