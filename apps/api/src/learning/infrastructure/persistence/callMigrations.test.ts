import { type Call, Instant } from '@mygame/domain'
import { drizzle } from 'drizzle-orm/node-postgres'
import type { Client } from 'pg'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import {
  busyMayor,
  learnerTables,
  seedLearners,
} from '#account/infrastructure/persistence/migrationLearners.testSupport'
import {
  closeWithoutChanges,
  migratedThroughNext,
  openEmptyDatabase,
  readStoredRows,
  type StoredTables,
} from '#platform/infrastructure/persistence/migrationDatabase.testSupport'
import { DrizzleCalls } from './DrizzleCalls'

const migrationsBeforeCalls = 61

const callId = '00000000-0000-4000-9000-0000000000f1'

const noon = Instant.fromEpochMilliseconds(Date.parse('2026-12-27T12:00:00Z'))

const answeredCall: Call = {
  id: callId,
  playerId: busyMayor,
  storyId: 'the-demo-moved',
  phraseWordIds: ['word-128', 'word-160', 'word-235'],
  saidWordIds: [],
  answeredAt: noon,
  firstReplyAt: undefined,
  finishedAt: undefined,
  replyCount: 0,
  requestCount: 0,
  usage: undefined,
  lastFailure: undefined,
}

const updatedCall = (client: Client, assignments: string): Promise<unknown> =>
  client.query(`UPDATE calls SET ${assignments} WHERE id = $1`, [callId])

describe('the calls migration', () => {
  let client: Client
  let before: StoredTables

  beforeEach(async () => {
    client = await openEmptyDatabase()
    await migratedThroughNext(client, migrationsBeforeCalls, async () => {
      await seedLearners(client, {})
      before = await readStoredRows(client, learnerTables)
    })
  })

  afterEach(async () => {
    await closeWithoutChanges(client)
  })

  it('leaves every row of every other table as it was', async () => {
    expect(await readStoredRows(client, learnerTables)).toEqual(before)
  })

  it('records a call of a player stored before the migration', async () => {
    const calls = new DrizzleCalls(drizzle(client))

    await calls.recordAnswered(answeredCall)

    expect(await calls.find(callId)).toEqual(answeredCall)
  })

  it("deletes a deleted player's calls", async () => {
    const calls = new DrizzleCalls(drizzle(client))
    await calls.recordAnswered(answeredCall)

    await client.query('DELETE FROM players WHERE id = $1', [busyMayor])

    expect(await calls.find(callId)).toBe(undefined)
  })

  it('refuses a second call with no reply for one player', async () => {
    await new DrizzleCalls(drizzle(client)).recordAnswered(answeredCall)

    await expect(
      client.query(
        `INSERT INTO calls (id, player_id, story_id, phrase_word_ids, said_word_ids, answered_at, reply_count, request_count)
         SELECT '00000000-0000-4000-9000-0000000000f2', player_id, story_id, phrase_word_ids, said_word_ids, answered_at, reply_count, request_count FROM calls`,
      ),
    ).rejects.toThrow(/calls_one_unreplied_per_player/)
  })

  it.each([
    ['of two phrases', "phrase_word_ids = '{word-128,word-160}'", 'calls_three_phrases'],
    [
      'that said a phrase it never asked for',
      "said_word_ids = '{word-1}'",
      'calls_said_among_phrases',
    ],
    ['with a reply and no instant of it', 'reply_count = 1', 'calls_first_reply_counted'],
    ['finished with no reply', 'finished_at = now()', 'calls_finished_after_a_reply'],
    ['with a model and no tokens', "model_id = 'openai/gpt-oss-20b'", 'calls_usage_whole'],
  ])('refuses a call %s', async (_, assignments, constraint) => {
    await new DrizzleCalls(drizzle(client)).recordAnswered(answeredCall)

    await expect(updatedCall(client, assignments)).rejects.toThrow(constraint)
  })
})
