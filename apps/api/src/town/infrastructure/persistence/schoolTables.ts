import { sql } from 'drizzle-orm'
import { check, integer, pgTable, primaryKey, text, timestamp, uuid } from 'drizzle-orm/pg-core'
import { players } from '#account/infrastructure/persistence/accountTables'
import { townResource } from './townTables'

export const earnedSkills = pgTable(
  'earned_skills',
  {
    playerId: uuid('player_id')
      .notNull()
      .references(() => players.id, { onDelete: 'cascade' }),
    lessonId: text('lesson_id').notNull(),
    resource: townResource('resource').notNull(),
    ratePercent: integer('rate_percent').notNull(),
    earnedAt: timestamp('earned_at', { withTimezone: true }).notNull(),
  },
  (table) => [
    primaryKey({ name: 'earned_skills_pkey', columns: [table.playerId, table.lessonId] }),
    check('earned_skills_rate_percent_positive', sql`${table.ratePercent} >= 1`),
  ],
)
