import type { LearnerOverview } from '@mygame/contracts'
import { Client } from 'pg'
import { afterAll, assert, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { createApp } from '#app'
import type { ComposedServer } from '#composeServer'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'
import {
  databaseUrl,
  type LearnerApp,
  learnerOf as learnerIn,
  learnerRequests,
  learnerServer,
  movableClock,
  runSql,
  withNoLessons,
} from './learnerRequests.testSupport'

const rowCountsOfEveryTable = async (): Promise<Record<string, number>> => {
  const client = new Client({ connectionString: databaseUrl() })
  await client.connect()
  try {
    const tables = await client.query<{ table_name: string }>(
      `SELECT table_name FROM information_schema.tables WHERE table_schema = 'public' AND table_type = 'BASE TABLE' ORDER BY table_name`,
    )
    const counts: Record<string, number> = {}
    for (const { table_name } of tables.rows) {
      const counted = await client.query<{ count: string }>(
        `SELECT count(*) AS count FROM "${table_name}"`,
      )
      counts[table_name] = Number(counted.rows[0]?.count)
    }
    return counts
  } finally {
    await client.end()
  }
}

describe('the learner read', () => {
  let server: ComposedServer
  let app: LearnerApp

  beforeAll(() => {
    server = learnerServer()
  })

  afterAll(async () => {
    await server.close()
  })

  beforeEach(async () => {
    await runSql(truncatePlayerTables)
    app = createApp({ ...server, clock: movableClock() })
  })

  const { signUp, readLearner } = learnerRequests(() => app)

  const learnerOf = async (cookie: string): Promise<LearnerOverview> => {
    const response = await readLearner(cookie)
    expect(response.status).toBe(200)
    return learnerIn(response)
  }

  it('reads the learner of a player who just signed up', async () => {
    const ana = await signUp('ana@example.com')

    expect(await learnerOf(ana)).toMatchObject({
      bandLines: [],
      learning: { retainedWords: null },
      stableWordCount: 0,
      retainedWordCount: 0,
      nextStep: { kind: 'lessonToStudy', lessonId: 'lesson-1', text: null },
      chromePhase: 'scaffold',
      scaffold: 'es',
      nextDueAt: null,
      readAt: '2026-11-05T08:00:00.000Z',
    })
  })

  it('flags each lesson the learner retained', async () => {
    const ana = await signUp('ana@example.com')
    await runSql(
      `INSERT INTO retained_lessons (player_id, lesson_id, retained_at) SELECT id, 'lesson-2', '2026-11-04T08:00:00Z' FROM players`,
    )

    const { lessons } = await learnerOf(ana)

    expect(lessons.filter(({ isRetained }) => isRetained).map(({ id }) => id)).toEqual(['lesson-2'])
  })

  const holdLessonOneCards = async (): Promise<void> => {
    await runSql(
      `INSERT INTO cards (player_id, word_id, state, step, entered_at)
       SELECT id, 'lesson-1-1', 'learning', 0, '2026-11-04T08:00:00Z' FROM players`,
    )
    await runSql(
      `INSERT INTO cards (player_id, word_id, state, stability, difficulty, last_review_at, last_rating, entered_at)
       SELECT id, 'lesson-1-2', 'review', 12, 5, '2026-11-04T09:00:00Z', 'good', '2026-11-04T08:00:00Z' FROM players`,
    )
  }

  it('counts the stable words the learner holds', async () => {
    const ana = await signUp('ana@example.com')
    await runSql(
      `INSERT INTO cards (player_id, word_id, state, stability, difficulty, last_review_at, last_rating, entered_at)
       SELECT id, 'stable-' || n, 'review', 12, 5, '2026-11-01T08:00:00Z', 'good', '2026-11-01T07:00:00Z'
       FROM players, generate_series(1, 3) n`,
    )

    const { stableWordCount, retainedWordCount } = await learnerOf(ana)

    expect([stableWordCount, retainedWordCount]).toEqual([3, 0])
  })

  const lessonOneOf = ({ lessons }: LearnerOverview): LearnerOverview['lessons'][number] => {
    const [lessonOne] = lessons.filter(({ id }) => id === 'lesson-1')
    assert(lessonOne !== undefined)
    return lessonOne
  }

  it('reads a word from its card’s entry until its first review', async () => {
    const ana = await signUp('ana@example.com')
    await holdLessonOneCards()

    const { words } = lessonOneOf(await learnerOf(ana))

    expect(words.map(({ wordId, reading }) => [wordId, reading !== null])).toEqual([
      ['lesson-1-1', true],
      ['lesson-1-2', false],
      ['lesson-1-3', false],
      ['lesson-1-4', false],
      ['lesson-1-5', false],
    ])
  })

  it('counts the words of a lesson the learner holds no card for', async () => {
    const ana = await signUp('ana@example.com')
    await holdLessonOneCards()

    expect(lessonOneOf(await learnerOf(ana)).enteringWordCount).toBe(3)
  })

  it('answers 0 of 875 for band 1 when it starts', async () => {
    const ana = await signUp('ana@example.com')
    await runSql(
      `INSERT INTO band_starts (player_id, band, started_at) SELECT id, 1, '2026-11-05T08:00:00Z' FROM players`,
    )

    const { bandLines } = await learnerOf(ana)

    expect(bandLines).toEqual([{ band: 1, count: 0, total: 875 }])
  })

  it('reads the learner of a studied lesson that left the curriculum', async () => {
    const ana = await signUp('ana@example.com')
    await holdLessonOneCards()
    app = createApp({
      ...server,
      clock: movableClock(),
      lessons: withNoLessons(server.lessons),
    })

    expect((await learnerOf(ana)).lessons).toEqual([])
  })

  it('writes no row on a read', async () => {
    const ana = await signUp('ana@example.com')
    const before = await rowCountsOfEveryTable()

    await learnerOf(ana)

    expect(await rowCountsOfEveryTable()).toEqual(before)
  })
})
