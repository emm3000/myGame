import { Instant } from '@mygame/domain'
import { drizzle } from 'drizzle-orm/node-postgres'
import type { Client } from 'pg'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import {
  closeWithoutChanges,
  migratedThroughNext,
  openEmptyDatabase,
} from '#platform/infrastructure/persistence/migrationDatabase.testSupport'
import { DrizzleRetainedLessonRepository } from './DrizzleRetainedLessonRepository'

const learnerId = '00000000-0000-4000-8000-0000000000e1'

const migrationsBeforeRetainedLessons = 49

const instantAt = (iso: string): Instant => Instant.fromEpochMilliseconds(Date.parse(iso))

describe('the retained lessons migration', () => {
  let client: Client

  beforeEach(async () => {
    client = await openEmptyDatabase()
    await migratedThroughNext(client, migrationsBeforeRetainedLessons, async () => {
      await client.query(
        `INSERT INTO players (id, email, password_hash, created_at, report_read_at, scaffold)
         VALUES ($1, 'learner@example.com', 'argon2id-hash', '2026-12-01T08:00:00Z', '2026-12-01T08:00:00Z', 'es')`,
        [learnerId],
      )
      await client.query(
        `INSERT INTO earned_skills (player_id, lesson_id, resource, rate_percent, earned_at)
         VALUES ($1, 'lesson-2', 'material', 5, '2026-12-05T09:30:00Z'),
                ($1, 'lesson-1', 'food', 5, '2026-12-03T10:15:00Z')`,
        [learnerId],
      )
    })
  })

  afterEach(async () => {
    await closeWithoutChanges(client)
  })

  it('retains every lesson whose skill was earned, at the instant it was earned', async () => {
    const retainedLessons = new DrizzleRetainedLessonRepository(drizzle(client))

    expect(await retainedLessons.retainedLessonsOf(learnerId)).toEqual({
      ok: true,
      value: [
        { lessonId: 'lesson-1', retainedAt: instantAt('2026-12-03T10:15:00Z') },
        { lessonId: 'lesson-2', retainedAt: instantAt('2026-12-05T09:30:00Z') },
      ],
    })
  })
})

describe('the retained lessons copy that follows the first', () => {
  let client: Client

  beforeEach(async () => {
    client = await openEmptyDatabase()
    await migratedThroughNext(client, migrationsBeforeRetainedLessons + 1, async () => {
      await client.query(
        `INSERT INTO players (id, email, password_hash, created_at, report_read_at, scaffold)
         VALUES ($1, 'learner@example.com', 'argon2id-hash', '2026-12-01T08:00:00Z', '2026-12-01T08:00:00Z', 'es')`,
        [learnerId],
      )
      await client.query(
        `INSERT INTO earned_skills (player_id, lesson_id, resource, rate_percent, earned_at)
         VALUES ($1, 'lesson-1', 'food', 5, '2026-12-03T10:15:00Z'),
                ($1, 'lesson-2', 'material', 5, '2026-12-05T09:30:00Z')`,
        [learnerId],
      )
      await client.query(
        `INSERT INTO retained_lessons (player_id, lesson_id, retained_at)
         VALUES ($1, 'lesson-1', '2026-12-04T11:00:00Z')`,
        [learnerId],
      )
    })
  })

  afterEach(async () => {
    await closeWithoutChanges(client)
  })

  it('copies the skill the first copy missed and keeps the lesson already retained', async () => {
    const retainedLessons = new DrizzleRetainedLessonRepository(drizzle(client))

    expect(await retainedLessons.retainedLessonsOf(learnerId)).toEqual({
      ok: true,
      value: [
        { lessonId: 'lesson-1', retainedAt: instantAt('2026-12-04T11:00:00Z') },
        { lessonId: 'lesson-2', retainedAt: instantAt('2026-12-05T09:30:00Z') },
      ],
    })
  })
})
