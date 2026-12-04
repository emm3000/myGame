import { Instant } from '@mygame/domain'
import { drizzle } from 'drizzle-orm/node-postgres'
import type { Client } from 'pg'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import {
  closeWithoutChanges,
  migratedThroughNext,
  openEmptyDatabase,
} from '#platform/infrastructure/persistence/migrationDatabase.testSupport'
import { DrizzleFeedbackRequests } from './DrizzleFeedbackRequests'

const writerId = '00000000-0000-4000-8000-0000000000f1'

const migrationsBeforeSentenceFeedback = 48

const noon = Instant.fromEpochMilliseconds(Date.parse('2026-12-04T12:00:00Z'))

const insertedRequest = (client: Client, columns: string, values: string): Promise<unknown> =>
  client.query(
    `INSERT INTO sentence_feedback_requests (id, player_id, word_id, sentence, reading, asked_at${columns})
     VALUES ('00000000-0000-4000-9000-0000000000f1', $1, 'home', 'I go home.', 'i go home .', '2026-12-04T12:00:00Z'${values})`,
    [writerId],
  )

describe('the sentence feedback migration', () => {
  let client: Client

  beforeEach(async () => {
    client = await openEmptyDatabase()
    await migratedThroughNext(client, migrationsBeforeSentenceFeedback, async () => {
      await client.query(
        `INSERT INTO players (id, email, password_hash, created_at, report_read_at, scaffold)
         VALUES ($1, 'writer@example.com', 'argon2id-hash', '2026-12-01T08:00:00Z', '2026-12-01T08:00:00Z', 'es')`,
        [writerId],
      )
    })
  })

  afterEach(async () => {
    await closeWithoutChanges(client)
  })

  it('counts no request for a player stored before the migration', async () => {
    const requests = new DrizzleFeedbackRequests(drizzle(client))

    expect(await requests.requestsAfter(Instant.fromEpochMilliseconds(0))).toEqual([])
  })

  it('records a request of a player stored before the migration', async () => {
    const requests = new DrizzleFeedbackRequests(drizzle(client))

    await requests.record({
      id: '00000000-0000-4000-9000-0000000000f2',
      playerId: writerId,
      wordId: 'home',
      sentence: 'I go home.',
      reading: 'i go home .',
      askedAt: noon,
    })

    expect(await requests.requestsAfter(Instant.fromEpochMilliseconds(0))).toEqual([
      { playerId: writerId, askedAt: noon },
    ])
  })

  it('refuses a corrected answer stored with no correction', async () => {
    await expect(
      insertedRequest(
        client,
        ', kind, model_id, prompt_id, served_model, prompt_tokens, cached_tokens, completion_tokens',
        ", 'corrected', 'm', 'p', 'm', 1, 0, 1",
      ),
    ).rejects.toThrow(/sentence_feedback_requests_correction_when_corrected/)
  })

  it('refuses an answer stored without the model that gave it', async () => {
    await expect(insertedRequest(client, ', kind', ", 'natural'")).rejects.toThrow(
      /sentence_feedback_requests_answer_whole/,
    )
  })

  it('refuses a request that both failed and was answered', async () => {
    await expect(
      insertedRequest(
        client,
        ', kind, model_id, prompt_id, served_model, prompt_tokens, cached_tokens, completion_tokens, failure',
        ", 'natural', 'm', 'p', 'm', 1, 0, 1, 'TimedOut'",
      ),
    ).rejects.toThrow(/sentence_feedback_requests_one_end/)
  })
})
