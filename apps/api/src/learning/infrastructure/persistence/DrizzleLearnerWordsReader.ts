import {
  type DomainError,
  err,
  type LearnerWordsReader,
  ok,
  type PlayerId,
  type Result,
  type StoredLearnerWords,
} from '@mygame/domain'
import { eq } from 'drizzle-orm'
import { players } from '#account/infrastructure/persistence/accountTables'
import type { PostgresSession } from '#platform/infrastructure/persistence/connectPostgres'
import { aggregatedCardsOf, heldCardsOf } from './aggregatedCards'
import { aggregatedLatestReviewsOf, latestReviewsFrom } from './aggregatedLatestReviews'

export class DrizzleLearnerWordsReader implements LearnerWordsReader {
  constructor(private readonly database: PostgresSession) {}

  async storedWordsOf(
    playerId: PlayerId,
    lastReviews: number,
  ): Promise<Result<StoredLearnerWords, DomainError>> {
    const [row] = await this.database
      .select({
        scaffold: players.scaffold,
        cards: aggregatedCardsOf(players.id),
        latestReviews: aggregatedLatestReviewsOf(players.id, lastReviews),
      })
      .from(players)
      .where(eq(players.id, playerId))
    if (row === undefined) {
      return err({ kind: 'AccountNotFound', playerId })
    }
    const cards = heldCardsOf(row.cards, playerId)
    if (!cards.ok) {
      return cards
    }
    const reviewsByWord = latestReviewsFrom(row.latestReviews)
    return ok({
      scaffold: row.scaffold,
      cards: cards.value.map((held) => ({
        ...held,
        latestReviews: reviewsByWord.get(held.wordId) ?? [],
      })),
    })
  }
}
