import { Instant, type LoggedRating, type WordId } from '@mygame/domain'
import { type Column, eq, type SQL, sql } from 'drizzle-orm'
import { z } from 'zod'
import { memoryRating, reviewLog } from './learningTables'

const AggregatedReviewsSchema = z.array(
  z.strictObject({
    wordId: z.string(),
    rating: z.enum(memoryRating.enumValues),
    reviewedAt: z.string().transform((iso) => Instant.fromEpochMilliseconds(Date.parse(iso))),
  }),
)

export const aggregatedLatestReviewsOf = (
  playerId: Column,
  reviewsPerWord: number,
): SQL<unknown> => sql<unknown>`(
  SELECT coalesce(
    json_agg(
      json_build_object('wordId', word_id, 'rating', rating, 'reviewedAt', reviewed_at)
      ORDER BY word_id, recency
    ),
    '[]'::json
  )
  FROM (
    SELECT word_id, rating, reviewed_at,
      row_number() OVER (PARTITION BY word_id ORDER BY reviewed_at DESC, id DESC) AS recency
    FROM ${reviewLog}
    WHERE ${eq(reviewLog.playerId, playerId)}
  ) AS recent_reviews
  WHERE recency <= ${reviewsPerWord}
)`

export const latestReviewsFrom = (
  aggregate: unknown,
): ReadonlyMap<WordId, ReadonlyArray<LoggedRating>> => {
  const reviewsByWord = new Map<WordId, Array<LoggedRating>>()
  for (const { wordId, rating, reviewedAt } of AggregatedReviewsSchema.parse(aggregate)) {
    const reviews = reviewsByWord.get(wordId) ?? []
    reviews.push({ rating, reviewedAt })
    reviewsByWord.set(wordId, reviews)
  }
  return reviewsByWord
}
