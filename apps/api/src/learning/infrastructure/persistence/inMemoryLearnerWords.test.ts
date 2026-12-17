import { inMemoryLearnerWords } from '@mygame/domain/testing'
import { learnerWordsReaderContract } from './learnerWordsReaderContract.testSupport'

learnerWordsReaderContract('inMemoryLearnerWords', async (players) =>
  inMemoryLearnerWords(
    players.map(({ playerId, scaffold, words }) => ({
      playerId,
      scaffold,
      cards: words.map(({ wordId, card, entries }) => ({
        wordId,
        card,
        latestReviews: entries.map(({ rating, reviewedAt }) => ({ rating, reviewedAt })).reverse(),
      })),
    })),
  ),
)
