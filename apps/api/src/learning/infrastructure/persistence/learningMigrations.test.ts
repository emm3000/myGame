import { drizzle } from 'drizzle-orm/node-postgres'
import type { Client } from 'pg'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import {
  ana,
  insertPlayersBeforeTheReport,
} from '#account/infrastructure/persistence/migrationPlayers.testSupport'
import {
  checkViolation,
  closeWithoutChanges,
  migratedFrom,
  migratedThroughNext,
  openEmptyDatabase,
} from '#platform/infrastructure/persistence/migrationDatabase.testSupport'
import { DrizzleCardRepository } from './DrizzleCardRepository'

describe('the learning memory migration', () => {
  let client: Client

  beforeEach(async () => {
    client = await openEmptyDatabase()
  })

  afterEach(async () => {
    await closeWithoutChanges(client)
  })

  it('holds no card for a player stored before the migration', async () => {
    await migratedFrom(client, 30, async () => {
      await insertPlayersBeforeTheReport(client)
    })

    expect(await new DrizzleCardRepository(drizzle(client)).cardsOf(ana.id)).toEqual({
      ok: true,
      value: [],
    })
  })
})

const shownFrameOwnerId = '00000000-0000-4000-8000-0000000000a7'

const migrationsBeforeTheShownFrame = 41

describe('the shown frame migration', () => {
  let client: Client

  beforeEach(async () => {
    client = await openEmptyDatabase()
    await migratedThroughNext(client, migrationsBeforeTheShownFrame, async () => {
      await client.query(
        `INSERT INTO players (id, email, password_hash, created_at, report_read_at)
         VALUES ($1, 'learner@example.com', 'argon2id-hash', '2026-11-12T08:00:00Z', '2026-11-12T08:00:00Z')`,
        [shownFrameOwnerId],
      )
      await client.query(
        `INSERT INTO cards (player_id, word_id, state, step, entered_at)
         VALUES ($1, 'lesson-1-1', 'learning', 0, '2026-11-12T09:00:00Z')`,
        [shownFrameOwnerId],
      )
      await client.query(
        `INSERT INTO pending_reviews (player_id, word_id, hint_shown) VALUES ($1, 'lesson-1-1', true)`,
        [shownFrameOwnerId],
      )
      await client.query(
        `INSERT INTO review_log (player_id, word_id, reviewed_at, format, answer, hint_shown, rating,
           before_state, before_step, before_entered_at,
           after_state, after_step, after_stability, after_difficulty, after_last_review_at, after_last_rating, after_entered_at)
         VALUES ($1, 'lesson-1-1', '2026-11-12T09:00:00Z', 'recognition', 'abc12345', false, 'good',
           'learning', 0, '2026-11-12T09:00:00Z',
           'learning', 1, 2.3, 2.1, '2026-11-12T09:00:00Z', 'good', '2026-11-12T09:00:00Z')`,
        [shownFrameOwnerId],
      )
    })
  })

  afterEach(async () => {
    await closeWithoutChanges(client)
  })

  it('keeps a review logged before the migration with no frame', async () => {
    const logged = await client.query('SELECT word_id, shown_frame FROM review_log')

    expect(logged.rows).toEqual([{ word_id: 'lesson-1-1', shown_frame: null }])
  })

  it('keeps a pending review stored before the migration with no frame', async () => {
    const pending = await client.query('SELECT word_id, shown_frame FROM pending_reviews')

    expect(pending.rows).toEqual([{ word_id: 'lesson-1-1', shown_frame: null }])
  })
})

const typedSentenceOwnerId = '00000000-0000-4000-8000-0000000000a9'

const migrationsBeforeTheTypedSentence = 56

const logRowWith = (format: string, sentenceGrade: string | null) => ({
  text: `INSERT INTO review_log (player_id, word_id, reviewed_at, format, sentence_grade, answer, hint_shown, rating,
     before_state, before_step, before_entered_at,
     after_state, after_step, after_stability, after_difficulty, after_last_review_at, after_last_rating, after_entered_at)
   VALUES ($1, 'lesson-1-1', '2026-12-16T09:10:00Z', $2, $3, 'home', false, 'hard',
     'learning', 0, '2026-12-14T09:00:00Z',
     'learning', 1, 2.3, 2.1, '2026-12-16T09:10:00Z', 'hard', '2026-12-14T09:00:00Z')`,
  values: [typedSentenceOwnerId, format, sentenceGrade],
})

describe('the typed sentence migration', () => {
  let client: Client
  let storedBefore: Record<'cards' | 'pending_reviews' | 'review_log', ReadonlyArray<object>>

  const rowsOf = async (table: keyof typeof storedBefore): Promise<ReadonlyArray<object>> =>
    (await client.query(`SELECT * FROM ${table}`)).rows

  beforeEach(async () => {
    client = await openEmptyDatabase()
    await migratedThroughNext(client, migrationsBeforeTheTypedSentence, async () => {
      await client.query(
        `INSERT INTO players (id, email, password_hash, created_at, report_read_at, scaffold)
         VALUES ($1, 'learner@example.com', 'argon2id-hash', '2026-12-14T08:00:00Z', '2026-12-14T08:00:00Z', 'es')`,
        [typedSentenceOwnerId],
      )
      await client.query(
        `INSERT INTO cards (player_id, word_id, state, stability, difficulty, last_review_at, last_rating, entered_at)
         VALUES ($1, 'lesson-1-1', 'review', 10.971, 2.1043, '2026-12-16T09:10:00Z', 'good', '2026-12-14T09:00:00Z')`,
        [typedSentenceOwnerId],
      )
      await client.query(
        `INSERT INTO pending_reviews (player_id, word_id, hint_shown, near_miss_answer, shown_frame)
         VALUES ($1, 'lesson-1-1', true, 'hoem', 'When do you go ____?')`,
        [typedSentenceOwnerId],
      )
      await client.query(
        `INSERT INTO review_log (player_id, word_id, reviewed_at, format, answer, near_miss_answer, hint_shown, rating,
           elapsed_days, shown_frame,
           before_state, before_stability, before_difficulty, before_last_review_at, before_last_rating, before_entered_at,
           after_state, after_stability, after_difficulty, after_last_review_at, after_last_rating, after_entered_at)
         VALUES ($1, 'lesson-1-1', '2026-12-16T09:10:00Z', 'recall', 'home', 'hoem', true, 'hard',
           2, 'This is my ____.',
           'review', 2.3065, 2.1181, '2026-12-14T09:10:00Z', 'good', '2026-12-14T09:00:00Z',
           'review', 10.971, 2.1043, '2026-12-16T09:10:00Z', 'good', '2026-12-14T09:00:00Z')`,
        [typedSentenceOwnerId],
      )
      storedBefore = {
        cards: await rowsOf('cards'),
        pending_reviews: await rowsOf('pending_reviews'),
        review_log: await rowsOf('review_log'),
      }
    })
  })

  afterEach(async () => {
    await closeWithoutChanges(client)
  })

  it('keeps a card stored before the migration unchanged', async () => {
    expect(storedBefore.cards).toHaveLength(1)
    expect(await rowsOf('cards')).toEqual(storedBefore.cards)
  })

  it('keeps a pending review stored before the migration with no typed sentence', async () => {
    expect(await rowsOf('pending_reviews')).toEqual([
      { ...storedBefore.pending_reviews[0], word_id: 'lesson-1-1', typed_sentence: null },
    ])
  })

  it('keeps a review logged before the migration with no sentence grade', async () => {
    expect(await rowsOf('review_log')).toEqual([
      { ...storedBefore.review_log[0], word_id: 'lesson-1-1', sentence_grade: null },
    ])
  })

  it.each(['recognition', 'recall'])('refuses a sentence grade on a %s', async (format) => {
    await expect(client.query(logRowWith(format, 'close'))).rejects.toMatchObject({
      code: checkViolation,
      constraint: 'review_log_sentence_grade_terms',
    })
  })
})
