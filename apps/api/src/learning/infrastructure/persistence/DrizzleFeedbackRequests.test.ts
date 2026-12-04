import { Instant } from '@mygame/domain'
import { drizzle } from 'drizzle-orm/node-postgres'
import { Pool } from 'pg'
import { afterAll, beforeAll } from 'vitest'
import { DrizzleAccounts } from '#account/infrastructure/persistence/DrizzleAccounts'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'
import { DrizzleFeedbackRequests } from './DrizzleFeedbackRequests'
import { feedbackRequestsContract } from './feedbackRequestsContract.testSupport'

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

feedbackRequestsContract('DrizzleFeedbackRequests', async () => {
  await pool.query(truncatePlayerTables)
  const database = drizzle(pool)
  const accounts = new DrizzleAccounts(database)
  return {
    requests: new DrizzleFeedbackRequests(database),
    signUp: async (playerId) => {
      await accounts.addPlayer({
        id: playerId,
        email: `${playerId}@example.com`,
        passwordHash: 'argon2id-hash',
        createdAt: Instant.fromEpochMilliseconds(Date.parse('2026-12-01T08:00:00Z')),
        scaffold: 'es',
      })
    },
  }
})
