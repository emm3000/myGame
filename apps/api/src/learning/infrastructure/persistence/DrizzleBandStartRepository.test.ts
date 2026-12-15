import { Instant } from '@mygame/domain'
import { drizzle } from 'drizzle-orm/node-postgres'
import { Pool } from 'pg'
import { afterAll, beforeAll, expect, it } from 'vitest'
import { players } from '#account/infrastructure/persistence/accountTables'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'
import { bandStartRepositoryContract } from './bandStartRepositoryContract.testSupport'
import { DrizzleBandStartRepository } from './DrizzleBandStartRepository'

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

const registerPlayers = async (playerIds: ReadonlyArray<string>): Promise<void> => {
  if (playerIds.length === 0) {
    return
  }
  await drizzle(pool)
    .insert(players)
    .values(
      playerIds.map((id) => ({
        id,
        email: `${id}@example.com`,
        passwordHash: 'argon2id-hash',
        createdAt: new Date('2026-11-04T08:00:00Z'),
        reportReadAt: new Date('2026-11-04T08:00:00Z'),
        scaffold: 'es' as const,
      })),
    )
}

bandStartRepositoryContract('DrizzleBandStartRepository', async () => {
  await pool.query(truncatePlayerTables)
  return { starts: new DrizzleBandStartRepository(drizzle(pool)), registerPlayers }
})

const ana = '00000000-0000-4000-8000-000000000001'

it('a band start keeps its band and instant and holds no held-out word', async () => {
  await pool.query(truncatePlayerTables)
  await registerPlayers([ana])
  await pool.query(
    `INSERT INTO band_starts (player_id, band, started_at) VALUES ($1, 1, '2026-11-23T09:10:00Z')`,
    [ana],
  )
  await pool.query(
    `INSERT INTO held_out_words (player_id, band, headword) VALUES ($1, 1, 'know')`,
    [ana],
  )

  const starts = await new DrizzleBandStartRepository(drizzle(pool)).bandStartsOf(ana)

  expect(starts).toEqual({
    ok: true,
    value: [
      { band: 1, startedAt: Instant.fromEpochMilliseconds(Date.parse('2026-11-23T09:10:00Z')) },
    ],
  })
})
