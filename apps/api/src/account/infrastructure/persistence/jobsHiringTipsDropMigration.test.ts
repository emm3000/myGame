import type { Client } from 'pg'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import {
  closeWithoutChanges,
  insertRows,
  migratedThroughNext,
  openEmptyDatabase,
  readStoredRows,
  type StoredTables,
} from '#platform/infrastructure/persistence/migrationDatabase.testSupport'
import {
  busyMayor,
  learnerTables,
  seedLearners,
  townlessLearner,
} from './migrationLearners.testSupport'
import { busyTown, idleTown, seedTownNews, seedTowns } from './migrationTowns.testSupport'

const migrationsBeforeTheDrop = 58

const droppedTables = [
  'town_jobs',
  'site_clean_ups',
  'town_hires',
  'town_hiring_orders',
  'player_seen_tips',
]

const keptTownTables = ['town_buildings', 'town_waiting_work', 'earned_skills']

const retiredKinds = [
  'hiring_delivered',
  'hiring_stopped',
  'job_back',
  'job_called_back',
  'clean_up_done',
  'clean_up_failed',
]

const seedDroppedTables = async (client: Client): Promise<void> => {
  const job = {
    region: 1,
    area: 2,
    site: 4,
    worker_count: 2,
    truck_count: 1,
    sent_at: '2026-12-10T08:00:00Z',
    one_way_seconds: 660,
    pay_money: 12,
    pay_food: 300,
    pay_power: 0,
    pay_material: 18,
    pay_percent_money: 100,
    pay_percent_food: 100,
    pay_percent_power: 100,
    pay_percent_material: 100,
  }
  await insertRows(client, {
    town_jobs: [
      {
        ...job,
        town_id: busyTown,
        hours: 2,
        has_arrived: false,
        called_back_at: '2026-12-10T08:05:00Z',
      },
      {
        ...job,
        town_id: idleTown,
        hours: 0,
        has_arrived: true,
        waste_size: 1,
        waste: 6,
        strength: 6,
      },
    ],
  })
  await insertRows(client, {
    site_clean_ups: [
      {
        town_id: busyTown,
        sent_at: '2026-12-09T08:00:00Z',
        region: 1,
        area: 2,
        site: 4,
        cleaned_at: '2026-12-09T08:10:00Z',
      },
    ],
  })
  await insertRows(client, {
    town_hires: [
      { town_id: busyTown, hire: 'worker', count: 3 },
      { town_id: idleTown, hire: 'truck', count: 0 },
    ],
  })
  await insertRows(client, {
    town_hiring_orders: [
      {
        town_id: busyTown,
        hire: 'truck',
        count: 4,
        cost_money: 40,
        cost_food: 0,
        cost_power: 0,
        cost_material: 0,
        seconds_per_hire: 120,
        started_at: '2026-12-10T08:00:00Z',
      },
    ],
  })
  await insertRows(client, {
    player_seen_tips: [
      { player_id: busyMayor, tip: 'people' },
      { player_id: townlessLearner, tip: 'office' },
    ],
  })
}

const seedEveryTable = async (client: Client): Promise<void> => {
  await seedLearners(client, {
    report_read_at: '2026-12-01T08:00:00Z',
    report_served_at: '2026-12-02T08:00:00.654321Z',
  })
  await seedTowns(client)
  await client.query("UPDATE towns SET seen_at = '2026-12-13T10:00:00Z' WHERE id = $1", [busyTown])
  await seedTownNews(client)
  await seedDroppedTables(client)
}

describe('the migration that drops the jobs, the hiring and the tips', () => {
  let client: Client
  let before: StoredTables

  beforeEach(async () => {
    client = await openEmptyDatabase()
    await migratedThroughNext(client, migrationsBeforeTheDrop, async () => {
      await seedEveryTable(client)
      before = await readStoredRows(client, [
        ...learnerTables,
        ...droppedTables,
        ...keptTownTables,
        'towns',
        'town_events',
      ])
    })
  })

  afterEach(async () => {
    await closeWithoutChanges(client)
  })

  const beforeOf = (tables: ReadonlyArray<string>): StoredTables =>
    Object.fromEntries(tables.map((table) => [table, before[table] ?? []]))

  it('starts from a stored row in every table', () => {
    expect(Object.keys(before).filter((table) => before[table]?.length === 0)).toEqual([])
  })

  it("every row of the learner's twelve tables is the same before and after", async () => {
    expect(await readStoredRows(client, learnerTables)).toEqual(beforeOf(learnerTables))
  })

  it('the town, its buildings, its waiting work and its skills stay', async () => {
    const townsBefore = (before.towns ?? []).map(({ seen_at: _, ...town }) => town)

    expect(await readStoredRows(client, ['towns', ...keptTownTables])).toEqual({
      ...beforeOf(keptTownTables),
      towns: townsBefore,
    })
  })

  it("the building news stays and the six kinds' news goes", async () => {
    const { town_events: kept } = await readStoredRows(client, ['town_events'])

    expect(kept).toEqual(
      (before.town_events ?? []).filter(({ kind }) => !retiredKinds.includes(String(kind))),
    )
    expect(new Set(kept?.map(({ kind }) => kind))).toEqual(
      new Set([
        'building_work_finished',
        'building_work_stopped',
        'lesson_studied',
        'lesson_stopped',
        'skill_earned',
        'became_city',
      ]),
    )
  })

  it.each(droppedTables)('the table %s is gone', async (table) => {
    const found = await client.query('SELECT to_regclass($1) AS found', [`public.${table}`])

    expect(found.rows).toEqual([{ found: null }])
  })

  it('the type town_tip is gone and town_hire stays', async () => {
    const found = await client.query(
      "SELECT to_regtype('public.town_tip') AS tip, to_regtype('public.town_hire') AS hire",
    )

    expect(found.rows).toEqual([{ tip: null, hire: 'town_hire' }])
  })

  it('the column towns.seen_at is gone', async () => {
    const found = await client.query(
      `SELECT 1 FROM information_schema.columns
       WHERE table_schema = 'public' AND table_name = 'towns' AND column_name = 'seen_at'`,
    )

    expect(found.rowCount).toBe(0)
  })
})
