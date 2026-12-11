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

let pool: Pool

beforeAll(() => {
  pool = new Pool({ connectionString: databaseUrl() })
})

afterAll(async () => {
  await pool.end()
})

beforeEach(async () => {
  await pool.query(truncatePlayerTables)
  await drizzle(pool)
    .insert(players)
    .values({
      id: ana,
      email: 'ana@example.com',
      passwordHash: 'argon2id-hash',
      createdAt: new Date('2026-11-04T08:00:00Z'),
      reportReadAt: new Date('2026-11-04T08:00:00Z'),
      scaffold: 'es',
    })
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
          card: MemoryCard.entered(
            Instant.fromEpochMilliseconds(Date.parse('2026-11-10T09:00:00Z')),
          ),
        },
      ],
      retainedLessons: [{ lessonId: 'lesson-1' }],
      bandStarts: [],
      placementScores: [],
      scaffold: 'es',
      scaffoldVersion: 0,
    })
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
