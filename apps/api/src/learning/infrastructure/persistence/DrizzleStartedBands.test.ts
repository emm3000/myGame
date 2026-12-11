import { bandOf, Instant, type StartedBand } from '@mygame/domain'
import { asc, eq } from 'drizzle-orm'
import { drizzle } from 'drizzle-orm/node-postgres'
import { Pool } from 'pg'
import { afterAll, beforeAll } from 'vitest'
import { players } from '#account/infrastructure/persistence/accountTables'
import { bandStarts } from '#holdout/infrastructure/persistence/holdoutTables'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'
import { DrizzleStartedBands } from './DrizzleStartedBands'
import { startedBandsContract } from './startedBandsContract.testSupport'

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

const startedBandsOf = async (playerId: string): Promise<ReadonlyArray<StartedBand>> => {
  const rows = await drizzle(pool)
    .select({ band: bandStarts.band, startedAt: bandStarts.startedAt })
    .from(bandStarts)
    .where(eq(bandStarts.playerId, playerId))
    .orderBy(asc(bandStarts.band))
  return rows.flatMap(({ band, startedAt }) => {
    const known = bandOf(band)
    return known.ok
      ? [{ band: known.value, startedAt: Instant.fromEpochMilliseconds(startedAt.getTime()) }]
      : []
  })
}

startedBandsContract('DrizzleStartedBands', async () => {
  await pool.query(truncatePlayerTables)
  return { startedBands: new DrizzleStartedBands(drizzle(pool)), registerPlayers, startedBandsOf }
})
