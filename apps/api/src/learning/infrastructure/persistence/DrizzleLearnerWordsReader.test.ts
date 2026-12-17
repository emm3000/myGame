import { drizzle } from 'drizzle-orm/node-postgres'
import { Client, Pool } from 'pg'
import { afterAll, afterEach, beforeAll, describe, expect, it, vi } from 'vitest'
import { players } from '#account/infrastructure/persistence/accountTables'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'
import { DrizzleCardRepository } from './DrizzleCardRepository'
import { DrizzleLearnerWordsReader } from './DrizzleLearnerWordsReader'
import { DrizzleReviewLog } from './DrizzleReviewLog'
import {
  learnerWordsReaderContract,
  type ReviewedPlayer,
} from './learnerWordsReaderContract.testSupport'

function databaseUrl(): string {
  const url = process.env.DATABASE_URL
  if (!url) {
    throw new Error('DATABASE_URL is not set')
  }
  return url
}

let pool: Pool

beforeAll(() => {
  pool = new Pool({ connectionString: databaseUrl() })
})

afterAll(async () => {
  await pool.end()
})

afterEach(() => {
  vi.restoreAllMocks()
})

const seed = async ({ playerId, scaffold, words }: ReviewedPlayer): Promise<void> => {
  const database = drizzle(pool)
  await database.insert(players).values({
    id: playerId,
    email: `${playerId}@example.com`,
    passwordHash: 'argon2id-hash',
    createdAt: new Date('2026-12-16T08:00:00Z'),
    scaffold,
  })
  for (const { wordId, card, entries } of words) {
    await new DrizzleCardRepository(database).save(playerId, { wordId, card })
    for (const entry of entries) {
      await new DrizzleReviewLog(database).append(entry)
    }
  }
}

const arrange = async (
  reviewedPlayers: ReadonlyArray<ReviewedPlayer>,
): Promise<DrizzleLearnerWordsReader> => {
  await pool.query(truncatePlayerTables)
  for (const player of reviewedPlayers) {
    await seed(player)
  }
  return new DrizzleLearnerWordsReader(drizzle(pool))
}

learnerWordsReaderContract('DrizzleLearnerWordsReader', arrange)

describe('DrizzleLearnerWordsReader', () => {
  it('reads the cards and the review log in one statement', async () => {
    const ana = '00000000-0000-4000-8000-000000000001'
    const reader = await arrange([{ playerId: ana, scaffold: 'es', words: [] }])
    const query = vi.spyOn(Client.prototype, 'query')

    await reader.storedWordsOf(ana, 6)

    expect(query).toHaveBeenCalledTimes(1)
  })
})
