import type { Client } from 'pg'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import {
  closeWithoutChanges,
  migratedThroughNext,
  openEmptyDatabase,
} from '#platform/infrastructure/persistence/migrationDatabase.testSupport'

type StoredRow = Readonly<Record<string, unknown>>

type StoredTables = Readonly<Record<string, ReadonlyArray<StoredRow>>>

const migrationsBeforeTheDrop = 58

const busyMayor = '00000000-0000-4000-8000-0000000000a1'

const idleMayor = '00000000-0000-4000-8000-0000000000a2'

const townlessLearner = '00000000-0000-4000-8000-0000000000a3'

const busyTown = '00000000-0000-4000-8000-0000000000b1'

const idleTown = '00000000-0000-4000-8000-0000000000b2'

const learnerTables = [
  'players',
  'sessions',
  'account_tokens',
  'cards',
  'pending_reviews',
  'review_log',
  'band_starts',
  'placements',
  'placement_words',
  'placement_scores',
  'sentence_feedback_requests',
  'retained_lessons',
]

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

const insertRows = async (
  client: Client,
  table: string,
  rows: ReadonlyArray<StoredRow>,
): Promise<void> => {
  for (const row of rows) {
    const columns = Object.keys(row).join(', ')
    await client.query(
      `INSERT INTO ${table} (${columns})
       SELECT ${columns} FROM jsonb_populate_record(NULL::${table}, $1)`,
      [JSON.stringify(row)],
    )
  }
}

const storedRowsOf = async (
  client: Client,
  tables: ReadonlyArray<string>,
): Promise<StoredTables> => {
  const stored: Record<string, ReadonlyArray<StoredRow>> = {}
  for (const table of tables) {
    const found = await client.query<{ row: StoredRow }>(
      `SELECT to_jsonb(stored) AS row FROM ${table} AS stored ORDER BY to_jsonb(stored)::text`,
    )
    stored[table] = found.rows.map(({ row }) => row)
  }
  return stored
}

const seedAccounts = async (client: Client): Promise<void> => {
  const player = {
    password_hash: 'argon2id-hash',
    created_at: '2026-09-22T08:00:00.123456Z',
    report_read_at: '2026-12-01T08:00:00Z',
  }
  await insertRows(client, 'players', [
    {
      ...player,
      id: busyMayor,
      email: 'Busy@Example.com',
      scaffold: 'es',
      scaffold_version: 3,
      email_verified_at: '2026-09-22T08:05:00Z',
      report_served_at: '2026-12-02T08:00:00.654321Z',
    },
    { ...player, id: idleMayor, email: 'idle@example.com', scaffold: 'none' },
    { ...player, id: townlessLearner, email: 'townless@example.com', scaffold: 'es' },
  ])
  const expiresAt = '2027-01-22T08:00:00Z'
  await insertRows(client, 'sessions', [
    { token_digest: 'a'.repeat(64), player_id: busyMayor, expires_at: expiresAt },
    { token_digest: 'b'.repeat(64), player_id: townlessLearner, expires_at: expiresAt },
  ])
  await insertRows(client, 'account_tokens', [
    {
      token_digest: 'c'.repeat(64),
      player_id: busyMayor,
      kind: 'verify',
      expires_at: expiresAt,
      used_at: '2026-09-22T08:05:00Z',
    },
    {
      token_digest: 'd'.repeat(64),
      player_id: townlessLearner,
      kind: 'reset',
      expires_at: expiresAt,
    },
  ])
}

const seedCards = async (client: Client, playerId: string): Promise<void> => {
  await insertRows(client, 'cards', [
    {
      player_id: playerId,
      word_id: 'follow-up',
      state: 'review',
      stability: 10.971234567890123,
      difficulty: 2.1043,
      last_review_at: '2026-12-12T09:10:00.123456Z',
      last_rating: 'good',
      entered_at: '2026-12-01T09:00:00Z',
      retained_at: '2026-12-12T09:10:00.123456Z',
    },
    {
      player_id: playerId,
      word_id: 'school',
      state: 'learning',
      step: 0,
      entered_at: '2026-12-01T09:00:00Z',
    },
  ])
  await insertRows(client, 'pending_reviews', [
    {
      player_id: playerId,
      word_id: 'follow-up',
      hint_shown: true,
      near_miss_answer: 'follow-ups',
      shown_frame: 'I will ___ with you tomorrow.',
      typed_sentence: 'I will follow up with you tomorrow.',
    },
    { player_id: playerId, word_id: 'school', hint_shown: false },
  ])
}

const seedReviewLog = async (client: Client, playerId: string): Promise<void> => {
  const firstReview = {
    player_id: playerId,
    word_id: 'follow-up',
    reviewed_at: '2026-12-01T09:00:00Z',
    format: 'recognition',
    answer: 'follow-up',
    hint_shown: false,
    rating: 'good',
    before_state: 'learning',
    before_step: 0,
    before_entered_at: '2026-12-01T09:00:00Z',
    after_state: 'learning',
    after_step: 1,
    after_stability: 2.3065,
    after_difficulty: 2.1181,
    after_last_review_at: '2026-12-01T09:00:00Z',
    after_last_rating: 'good',
    after_entered_at: '2026-12-01T09:00:00Z',
  }
  const { before_step: _, after_step: __, ...review } = firstReview
  await insertRows(client, 'review_log', [
    firstReview,
    {
      ...review,
      reviewed_at: '2026-12-12T09:10:00.123456Z',
      format: 'sentence',
      near_miss_answer: 'follow-ups',
      elapsed_days: 11,
      shown_frame: 'I will ___ with you tomorrow.',
      sentence_grade: 'close',
      before_state: 'review',
      before_stability: 2.3065,
      before_difficulty: 2.1181,
      before_last_review_at: '2026-12-01T09:00:00Z',
      before_last_rating: 'good',
      before_retained_at: '2026-12-01T09:00:00Z',
      after_state: 'review',
      after_retained_at: '2026-12-12T09:10:00.123456Z',
    },
  ])
}

const seedPlacement = async (client: Client, playerId: string): Promise<void> => {
  const decidedAt = '2026-11-30T09:00:00Z'
  await insertRows(client, 'placements', [
    { player_id: playerId, kind: 'taken', decided_at: decidedAt },
  ])
  await insertRows(client, 'placement_words', [
    { player_id: playerId, band: 1, position: 1, word_id: 'school' },
    { player_id: playerId, band: 1, position: 2, word_id: 'follow-up' },
  ])
  await insertRows(client, 'placement_scores', [
    { player_id: playerId, band: 1, score: 27, taken_at: decidedAt },
  ])
  await insertRows(client, 'band_starts', [
    { player_id: playerId, band: 1, started_at: decidedAt },
    { player_id: playerId, band: 2, started_at: '2026-12-05T09:00:00Z' },
  ])
  await insertRows(client, 'retained_lessons', [
    { player_id: playerId, lesson_id: 'lesson-1', retained_at: '2026-12-12T09:10:00.123456Z' },
  ])
}

const seedSentenceFeedback = async (client: Client, playerId: string): Promise<void> => {
  const asked = {
    player_id: playerId,
    word_id: 'follow-up',
    sentence: 'I follow up you tomorrow.',
    reading: 'i follow up you tomorrow',
    asked_at: '2026-12-12T09:12:00Z',
  }
  const idOf = (ending: string): string => playerId.slice(0, -4) + ending + playerId.slice(-2)
  await insertRows(client, 'sentence_feedback_requests', [
    {
      ...asked,
      id: idOf('c1'),
      kind: 'corrected',
      correction: "I'll follow up with you tomorrow.",
      model_id: 'model',
      prompt_id: 'prompt',
      served_model: 'served-model',
      prompt_tokens: 420,
      cached_tokens: 0,
      completion_tokens: 31,
    },
    { ...asked, id: idOf('c2'), failure: 'timeout' },
    { ...asked, id: idOf('c3') },
  ])
}

const seedTowns = async (client: Client): Promise<void> => {
  const town = { money: 120, food: 50, power: 20, material: 10, stored_at: '2026-12-10T08:00:00Z' }
  await insertRows(client, 'towns', [
    {
      ...town,
      id: busyTown,
      player_id: busyMayor,
      region: 3,
      area: 4,
      site: 5,
      name: 'Maple Falls',
      full_since_money: '2026-12-11T07:00:00Z',
      full_since_food: '2026-12-11T07:00:00Z',
      full_since_power: '2026-12-11T07:00:00Z',
      full_since_material: '2026-12-11T07:00:00Z',
      work_building: 'office',
      work_level: 2,
      work_started_at: '2026-12-10T08:00:00Z',
      work_finishes_at: '2026-12-10T09:00:00Z',
      work_cost_money: 40,
      work_cost_food: 0,
      work_cost_power: 5,
      work_cost_material: 2,
      seen_at: '2026-12-13T10:00:00Z',
    },
    {
      ...town,
      id: idleTown,
      player_id: idleMayor,
      region: 1,
      area: 1,
      site: 1,
      name: 'Cedar Hill',
    },
  ])
  await insertRows(client, 'town_buildings', [
    { town_id: busyTown, building: 'homes', level: 3 },
    { town_id: busyTown, building: 'office', level: 1 },
    { town_id: idleTown, building: 'homes', level: 1 },
  ])
  await insertRows(client, 'town_waiting_work', [
    {
      town_id: busyTown,
      position: 0,
      building: 'farm',
      level: 2,
      cost_money: 60,
      cost_food: 0,
      cost_power: 0,
      cost_material: 80,
      duration_seconds: 240,
    },
  ])
  await insertRows(client, 'earned_skills', [
    {
      player_id: busyMayor,
      lesson_id: 'lesson-1',
      resource: 'food',
      rate_percent: 5,
      earned_at: '2026-12-01T09:10:00Z',
    },
  ])
}

const seedTownNews = async (client: Client): Promise<void> => {
  for (const townId of [busyTown, idleTown]) {
    const event = { town_id: townId, occurred_at: '2026-12-10T08:00:00.123456Z' }
    const hired = { ...event, hire: 'worker', count: 2 }
    const atSite = { ...event, region: 1, area: 2, site: 4 }
    await insertRows(client, 'town_events', [
      { ...event, kind: 'building_work_finished', building: 'farm', level: 1 },
      { ...event, kind: 'building_work_stopped', building: 'homes', level: 2, amount_money: 45 },
      { ...event, kind: 'lesson_studied', lesson_id: 'lesson-1' },
      { ...event, kind: 'lesson_stopped', lesson_id: 'lesson-2' },
      {
        ...event,
        kind: 'skill_earned',
        lesson_id: 'lesson-1',
        resource: 'food',
        rate_percent: 5,
      },
      { ...event, kind: 'became_city' },
      { ...hired, kind: 'hiring_delivered' },
      { ...hired, kind: 'hiring_stopped', stopped_count: 1, amount_money: 40 },
      { ...atSite, kind: 'job_back', amount_money: 90 },
      { ...atSite, kind: 'job_called_back', amount_money: 30 },
      { ...atSite, kind: 'clean_up_done', amount_money: 40 },
      { ...atSite, kind: 'clean_up_failed' },
    ])
  }
}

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
  await insertRows(client, 'town_jobs', [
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
  ])
  await insertRows(client, 'site_clean_ups', [
    {
      town_id: busyTown,
      sent_at: '2026-12-09T08:00:00Z',
      region: 1,
      area: 2,
      site: 4,
      cleaned_at: '2026-12-09T08:10:00Z',
    },
  ])
  await insertRows(client, 'town_hires', [
    { town_id: busyTown, hire: 'worker', count: 3 },
    { town_id: idleTown, hire: 'truck', count: 0 },
  ])
  await insertRows(client, 'town_hiring_orders', [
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
  ])
  await insertRows(client, 'player_seen_tips', [
    { player_id: busyMayor, tip: 'people' },
    { player_id: townlessLearner, tip: 'office' },
  ])
}

const seedEveryTable = async (client: Client): Promise<void> => {
  await seedAccounts(client)
  for (const playerId of [busyMayor, idleMayor, townlessLearner]) {
    await seedCards(client, playerId)
    await seedReviewLog(client, playerId)
    await seedPlacement(client, playerId)
    await seedSentenceFeedback(client, playerId)
  }
  await seedTowns(client)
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
      before = await storedRowsOf(client, [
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
    expect(await storedRowsOf(client, learnerTables)).toEqual(beforeOf(learnerTables))
  })

  it('the town, its buildings, its waiting work and its skills stay', async () => {
    const townsBefore = (before.towns ?? []).map(({ seen_at: _, ...town }) => town)

    expect(await storedRowsOf(client, ['towns', ...keptTownTables])).toEqual({
      ...beforeOf(keptTownTables),
      towns: townsBefore,
    })
  })

  it("the building news stays and the six kinds' news goes", async () => {
    const { town_events: kept } = await storedRowsOf(client, ['town_events'])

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
