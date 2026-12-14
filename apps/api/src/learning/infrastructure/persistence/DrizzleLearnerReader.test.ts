import { Instant, MemoryCard } from '@mygame/domain'
import { drizzle } from 'drizzle-orm/node-postgres'
import { Client, Pool } from 'pg'
import {
  afterAll,
  afterEach,
  assert,
  beforeAll,
  beforeEach,
  describe,
  expect,
  it,
  vi,
} from 'vitest'
import { players } from '#account/infrastructure/persistence/accountTables'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'
import { DrizzleLearnerReader } from './DrizzleLearnerReader'

function databaseUrl(): string {
  const url = process.env.DATABASE_URL
  if (!url) {
    throw new Error('DATABASE_URL is not set')
  }
  return url
}

const ana = '00000000-0000-4000-8000-000000000001'
const nobody = '00000000-0000-4000-8000-000000000002'
const bea = '00000000-0000-4000-8000-000000000003'

const instantAt = (iso: string): Instant => Instant.fromEpochMilliseconds(Date.parse(iso))

let pool: Pool

beforeAll(() => {
  pool = new Pool({ connectionString: databaseUrl() })
})

afterAll(async () => {
  await pool.end()
})

const register = async (id: string, email: string): Promise<void> => {
  await drizzle(pool)
    .insert(players)
    .values({
      id,
      email,
      passwordHash: 'argon2id-hash',
      createdAt: new Date('2026-11-04T08:00:00Z'),
      reportReadAt: new Date('2026-11-04T08:00:00Z'),
      scaffold: 'es',
    })
}

beforeEach(async () => {
  await pool.query(truncatePlayerTables)
  await register(ana, 'ana@example.com')
})

afterEach(() => {
  vi.restoreAllMocks()
})

const statementsWhile = async (read: () => Promise<unknown>): Promise<ReadonlyArray<unknown>> => {
  const statements: Array<unknown> = []
  const query = Client.prototype.query
  vi.spyOn(Client.prototype, 'query').mockImplementation(function (
    this: Client,
    ...parameters: Parameters<typeof query>
  ) {
    statements.push(parameters[0])
    return Reflect.apply(query, this, parameters)
  })
  await read()
  vi.restoreAllMocks()
  return statements
}

describe('DrizzleLearnerReader', () => {
  it("reads the learner's cards, retained lessons and scaffold", async () => {
    await pool.query(
      `INSERT INTO cards (player_id, word_id, state, step, entered_at) VALUES ('${ana}', 'home', 'learning', 0, '2026-11-10T09:00:00Z')`,
    )
    await pool.query(
      `INSERT INTO retained_lessons (player_id, lesson_id, retained_at) VALUES ('${ana}', 'lesson-1', '2026-11-10T09:00:00Z')`,
    )

    const read = await new DrizzleLearnerReader(drizzle(pool)).storedLearnerOf(ana)

    assert(read.ok)
    expect(read.value).toEqual({
      cards: [
        {
          wordId: 'home',
          card: MemoryCard.entered(instantAt('2026-11-10T09:00:00Z')),
        },
      ],
      retainedLessons: [{ lessonId: 'lesson-1' }],
      bandStarts: [],
      placementScores: [],
      scaffold: 'es',
      scaffoldVersion: 0,
    })
  })

  it("reads the learner's band starts with their held-out words and checks", async () => {
    await register(bea, 'bea@example.com')
    const startedAt = instantAt('2026-11-10T08:55:00Z')
    const closedAt = instantAt('2027-04-27T09:00:00Z')
    await pool.query(`
      INSERT INTO band_starts (player_id, band, started_at) VALUES
        ('${ana}', 2, '2026-11-10T08:55:00Z'),
        ('${ana}', 1, '2026-11-10T08:55:00Z'),
        ('${bea}', 1, '2026-11-10T08:55:00Z');
      INSERT INTO held_out_words (player_id, band, headword) VALUES
        ('${ana}', 2, 'say'), ('${ana}', 1, 'know'), ('${ana}', 1, 'go'), ('${bea}', 1, 'go');
      INSERT INTO holdout_checks (player_id, band, week, kind, begun_at, closed_at, held_out_score, practised_score) VALUES
        ('${ana}', 1, 24, 'skipped', NULL, '2027-04-27T09:00:00Z', NULL, NULL),
        ('${ana}', 2, 8, 'taken', '2026-11-10T08:55:00Z', '2027-04-27T09:00:00Z', 1, 2),
        ('${ana}', 2, 24, 'begun', '2027-04-27T09:00:00Z', NULL, NULL, NULL);
      INSERT INTO holdout_check_words (player_id, band, week, position, word_id, is_held_out) VALUES
        ('${ana}', 2, 8, 1, 'word-say', true), ('${ana}', 2, 8, 2, 'word-time', false),
        ('${ana}', 2, 24, 1, 'word-say', true), ('${ana}', 2, 24, 2, 'word-time', false)
    `)
    const sample = { wordIds: ['word-say', 'word-time'], heldOutWordIds: ['word-say'] }

    const read = await new DrizzleLearnerReader(drizzle(pool)).storedLearnerOf(ana)

    assert(read.ok)
    expect(read.value.bandStarts).toEqual([
      {
        band: 1,
        startedAt,
        heldOutWords: ['go', 'know'],
        checks: [{ kind: 'skipped', week: 24, skippedAt: closedAt }],
      },
      {
        band: 2,
        startedAt,
        heldOutWords: ['say'],
        checks: [
          {
            kind: 'taken',
            week: 8,
            begunAt: startedAt,
            sample,
            heldOutScore: 1,
            practisedScore: 2,
            takenAt: closedAt,
          },
          { kind: 'begun', week: 24, begunAt: closedAt, sample },
        ],
      },
    ])
  })

  it('reads the placement scores in band order', async () => {
    await pool.query(
      `INSERT INTO placements (player_id, kind, decided_at) VALUES ('${ana}', 'taken', '2026-11-10T08:10:00Z')`,
    )
    await pool.query(
      `INSERT INTO placement_scores (player_id, band, score, taken_at) VALUES ('${ana}', 2, 3, '2026-11-10T08:20:00Z'), ('${ana}', 1, 9, '2026-11-10T08:15:00Z')`,
    )

    const read = await new DrizzleLearnerReader(drizzle(pool)).storedLearnerOf(ana)

    assert(read.ok)
    expect(read.value.placementScores.map(({ band }) => band)).toEqual([1, 2])
  })

  it('reads the learner in one statement', async () => {
    const reader = new DrizzleLearnerReader(drizzle(pool))

    const statements = await statementsWhile(() => reader.storedLearnerOf(ana))

    expect(statements).toHaveLength(1)
  })

  it('refuses a player with no account as AccountNotFound', async () => {
    const read = await new DrizzleLearnerReader(drizzle(pool)).storedLearnerOf(nobody)

    expect(read).toEqual({ ok: false, error: { kind: 'AccountNotFound', playerId: nobody } })
  })
})
