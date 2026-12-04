import { sql } from 'drizzle-orm'
import { check, index, integer, pgEnum, pgTable, text, timestamp, uuid } from 'drizzle-orm/pg-core'
import { players } from '#account/infrastructure/persistence/accountTables'

export const feedbackKind = pgEnum('feedback_kind', ['natural', 'corrected', 'unclear'])

export const sentenceFeedbackRequests = pgTable(
  'sentence_feedback_requests',
  {
    id: uuid('id').primaryKey(),
    playerId: uuid('player_id')
      .notNull()
      .references(() => players.id, { onDelete: 'cascade' }),
    wordId: text('word_id').notNull(),
    sentence: text('sentence').notNull(),
    reading: text('reading').notNull(),
    askedAt: timestamp('asked_at', { withTimezone: true }).notNull(),
    kind: feedbackKind('kind'),
    correction: text('correction'),
    modelId: text('model_id'),
    promptId: text('prompt_id'),
    servedModel: text('served_model'),
    promptTokens: integer('prompt_tokens'),
    cachedTokens: integer('cached_tokens'),
    completionTokens: integer('completion_tokens'),
    failure: text('failure'),
  },
  (table) => [
    check(
      'sentence_feedback_requests_one_end',
      sql`num_nonnulls(${table.kind}, ${table.failure}) <= 1`,
    ),
    check(
      'sentence_feedback_requests_answer_whole',
      sql`num_nonnulls(${table.kind}, ${table.modelId}, ${table.promptId}, ${table.servedModel}, ${table.promptTokens}, ${table.cachedTokens}, ${table.completionTokens}) IN (0, 7)`,
    ),
    check(
      'sentence_feedback_requests_correction_when_corrected',
      sql`(${table.correction} IS NOT NULL) = (${table.kind} IS NOT DISTINCT FROM 'corrected')`,
    ),
    index('sentence_feedback_requests_answered_reading')
      .on(table.reading, table.askedAt)
      .where(sql`${table.kind} IS NOT NULL`),
    index('sentence_feedback_requests_asked_at').on(table.askedAt),
  ],
)
