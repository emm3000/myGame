import { sql } from 'drizzle-orm'
import {
  check,
  index,
  integer,
  pgTable,
  text,
  timestamp,
  uniqueIndex,
  uuid,
} from 'drizzle-orm/pg-core'
import { players } from '#account/infrastructure/persistence/accountTables'

export const calls = pgTable(
  'calls',
  {
    id: uuid('id').primaryKey(),
    playerId: uuid('player_id')
      .notNull()
      .references(() => players.id, { onDelete: 'cascade' }),
    storyId: text('story_id').notNull(),
    phraseWordIds: text('phrase_word_ids').array().notNull(),
    saidWordIds: text('said_word_ids').array().notNull(),
    answeredAt: timestamp('answered_at', { withTimezone: true }).notNull(),
    firstReplyAt: timestamp('first_reply_at', { withTimezone: true }),
    finishedAt: timestamp('finished_at', { withTimezone: true }),
    replyCount: integer('reply_count').notNull(),
    requestCount: integer('request_count').notNull(),
    modelId: text('model_id'),
    promptId: text('prompt_id'),
    servedModel: text('served_model'),
    promptTokens: integer('prompt_tokens'),
    cachedTokens: integer('cached_tokens'),
    completionTokens: integer('completion_tokens'),
    lastFailure: text('last_failure'),
  },
  (table) => [
    check('calls_three_phrases', sql`cardinality(${table.phraseWordIds}) = 3`),
    check('calls_said_among_phrases', sql`${table.saidWordIds} <@ ${table.phraseWordIds}`),
    check(
      'calls_first_reply_counted',
      sql`${table.replyCount} >= 0 AND (${table.replyCount} > 0) = (${table.firstReplyAt} IS NOT NULL)`,
    ),
    check(
      'calls_finished_after_a_reply',
      sql`${table.finishedAt} IS NULL OR ${table.firstReplyAt} IS NOT NULL`,
    ),
    check(
      'calls_usage_whole',
      sql`num_nonnulls(${table.modelId}, ${table.promptId}, ${table.servedModel}, ${table.promptTokens}, ${table.cachedTokens}, ${table.completionTokens}) IN (0, 6)`,
    ),
    uniqueIndex('calls_one_unreplied_per_player')
      .on(table.playerId)
      .where(sql`${table.firstReplyAt} IS NULL`),
    index('calls_first_reply_at').on(table.firstReplyAt),
  ],
)
