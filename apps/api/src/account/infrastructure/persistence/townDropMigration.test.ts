import { drizzle } from 'drizzle-orm/node-postgres'
import type { Client } from 'pg'
import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import { createApp } from '#app'
import { type ComposedServer, composeServer } from '#composeServer'
import { serviceEnvironment } from '#composeServer.testSupport'
import { composeStores } from '#composeStores'
import { fixedClock } from '#fixedClock.testSupport'
import {
  closeWithoutChanges,
  migratedThroughNext,
  openEmptyDatabase,
  readStoredRows,
  type StoredTables,
} from '#platform/infrastructure/persistence/migrationDatabase.testSupport'
import { DrizzleChromeProgressReader } from './DrizzleChromeProgressReader'
import { busyMayor, learnerTables, seedLearners } from './migrationLearners.testSupport'
import { seedTownNews, seedTowns } from './migrationTowns.testSupport'

const migrationsBeforeTheDrop = 60

const droppedTables = [
  'towns',
  'town_buildings',
  'town_waiting_work',
  'town_events',
  'earned_skills',
]

const droppedTypes = ['town_building', 'town_resource', 'town_event_kind', 'town_hire']

const droppedPlayerColumns = ['report_read_at', 'report_served_at']

const seedLearnersAndTowns = async (client: Client): Promise<void> => {
  await seedLearners(client, {
    report_read_at: '2026-12-01T08:00:00Z',
    report_served_at: '2026-12-02T08:00:00.654321Z',
  })
  await seedTowns(client)
  await seedTownNews(client)
}

describe('the migration that drops the town', () => {
  let client: Client
  let before: StoredTables

  beforeEach(async () => {
    client = await openEmptyDatabase()
    await migratedThroughNext(client, migrationsBeforeTheDrop, async () => {
      await seedLearnersAndTowns(client)
      before = await readStoredRows(client, [...learnerTables, ...droppedTables])
    })
  })

  afterEach(async () => {
    await closeWithoutChanges(client)
  })

  it('starts from a stored row in every table', () => {
    expect(Object.keys(before).filter((table) => before[table]?.length === 0)).toEqual([])
  })

  it("every row of the learner's twelve tables is the same before and after", async () => {
    const learnerBefore = Object.fromEntries(
      learnerTables.map((table) => [table, before[table] ?? []]),
    )
    const playersBefore = (before.players ?? []).map(
      ({ report_read_at: _, report_served_at: __, ...player }) => player,
    )

    expect(await readStoredRows(client, learnerTables)).toEqual({
      ...learnerBefore,
      players: playersBefore,
    })
  })

  it.each(droppedTables)('the table %s is gone', async (table) => {
    const found = await client.query('SELECT to_regclass($1) AS found', [`public.${table}`])

    expect(found.rows).toEqual([{ found: null }])
  })

  it.each(droppedTypes)('the type %s is gone', async (type) => {
    const found = await client.query('SELECT to_regtype($1) AS found', [`public.${type}`])

    expect(found.rows).toEqual([{ found: null }])
  })

  it.each(droppedPlayerColumns)('the column players.%s is gone', async (column) => {
    const found = await client.query(
      `SELECT 1 FROM information_schema.columns
       WHERE table_schema = 'public' AND table_name = 'players' AND column_name = $1`,
      [column],
    )

    expect(found.rowCount).toBe(0)
  })
})

const password = 'hierro-y-lana'

describe('the learner whose town the migration dropped', () => {
  let client: Client
  let server: ComposedServer

  beforeAll(() => {
    server = composeServer(
      { ...serviceEnvironment, DATABASE_URL: process.env.DATABASE_URL },
      apiPackagePath('content/'),
    )
  })

  afterAll(async () => {
    await server.close()
  })

  beforeEach(async () => {
    client = await openEmptyDatabase()
  })

  afterEach(async () => {
    await closeWithoutChanges(client)
  })

  const signInAndReadLearner = async (): Promise<unknown> => {
    const database = drizzle(client)
    const stores = composeStores(database)
    const app = createApp({
      ...server,
      ...stores,
      chromeProgress: new DrizzleChromeProgressReader(database),
      unitOfWork: { transact: (work) => work(stores) },
      clock: fixedClock('2026-12-17T08:00:00Z'),
    })
    const signedIn = await app.request('/auth/sign-in', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ email: 'busy@example.com', password }),
    })
    const [cookie = ''] = (signedIn.headers.get('set-cookie') ?? '').split(';')
    const learner = await app.request('/learner', { headers: { cookie } })
    return {
      signInStatus: signedIn.status,
      player: await signedIn.json(),
      learnerStatus: learner.status,
      learner: await learner.json(),
    }
  }

  it('the player whose town went signs in and reads the same learner as before', async () => {
    let readBefore: unknown
    await migratedThroughNext(client, migrationsBeforeTheDrop, async () => {
      await seedLearnersAndTowns(client)
      await client.query('UPDATE players SET password_hash = $2 WHERE id = $1', [
        busyMayor,
        await server.passwords.hashOf(password),
      ])
      readBefore = await signInAndReadLearner()
    })

    expect(readBefore).toMatchObject({
      signInStatus: 200,
      learnerStatus: 200,
      learner: { retainedWordCount: 1 },
    })
    expect(await signInAndReadLearner()).toEqual(readBefore)
  })
})
