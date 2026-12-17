import { type LessonReading, LessonReadingSchema } from '@mygame/contracts'
import { Client } from 'pg'
import { describe, expect, it } from 'vitest'
import { learnerRequests } from './learnerRequests.testSupport'
import { databaseUrl, learningWorld, type Player } from './learningRoutes.testSupport'

const learnerStateTables = ['cards', 'review_log', 'pending_reviews'] as const

const rowsOfTheLearnerState = async (): Promise<ReadonlyArray<ReadonlyArray<unknown>>> => {
  const client = new Client({ connectionString: databaseUrl() })
  await client.connect()
  try {
    const rowsByTable: Array<ReadonlyArray<unknown>> = []
    for (const table of learnerStateTables) {
      const { rows } = await client.query(`SELECT * FROM ${table} ORDER BY ${table}::text`)
      rowsByTable.push(rows)
    }
    return rowsByTable
  } finally {
    await client.end()
  }
}

describe('a lesson read again', () => {
  const world = learningWorld()
  const { send, studyToTheFirstRecall, recalled, readReviews } = world
  const { signUp } = learnerRequests(() => world.app)

  const readLesson = (player: Player, lessonId = 'lesson-1'): Promise<Response> =>
    send(player, 'GET', `/lessons/${lessonId}`)

  const readingOf = async (response: Response): Promise<LessonReading> => {
    expect(response.status).toBe(200)
    return LessonReadingSchema.parse(await response.json())
  }

  it('answers the word far from its review and counts the four that are due', async () => {
    const player = await studyToTheFirstRecall()
    await recalled(player, 'lesson-1-1')

    expect(await readingOf(await readLesson(player))).toEqual({
      lessonId: 'lesson-1',
      words: [
        {
          wordId: 'lesson-1-1',
          word: 'home',
          support: { shown: 'onTap', text: 'hogar', language: 'es' },
          frame: [
            { text: 'This is my ', support: null, isReadWord: false },
            { text: 'home', support: null, isReadWord: true },
            { text: '.', support: null, isReadWord: false },
          ],
        },
      ],
      keptCount: 4,
    })
  })

  it('answers a word 8 hours from its review and keeps it a second later', async () => {
    const player = await studyToTheFirstRecall()

    world.clock.setTo('2026-11-12T01:10:00Z')
    const eightHoursBefore = await readingOf(await readLesson(player))
    world.clock.setTo('2026-11-12T01:10:01Z')
    const aSecondLater = await readingOf(await readLesson(player))

    expect([eightHoursBefore.keptCount, aSecondLater.keptCount]).toEqual([0, 5])
  })

  it('refuses a lesson the curriculum lacks', async () => {
    const response = await readLesson(await world.signUp(), 'lesson-999')

    expect(response.status).toBe(404)
    expect(await response.text()).toBe('')
  })

  it('refuses a signed-out caller', async () => {
    const response = await readLesson({ cookie: '' })

    expect(response.status).toBe(401)
    expect(await response.text()).toBe('')
  })

  it("counts none of another player's words", async () => {
    const ana = await studyToTheFirstRecall()
    const bruno = { cookie: await signUp('bruno@example.com') }

    const anasReading = await readingOf(await readLesson(ana))
    const brunosReading = await readingOf(await readLesson(bruno))

    expect([anasReading.keptCount, brunosReading.keptCount]).toEqual([5, 0])
  })

  it('reading a lesson again changes no row of cards, review_log or pending_reviews', async () => {
    const player = await studyToTheFirstRecall()
    await recalled(player, 'lesson-1-1')
    await readReviews(player)
    const before = await rowsOfTheLearnerState()

    await readingOf(await readLesson(player))

    expect(before.map((rows) => rows.length > 0)).toEqual([true, true, true])
    expect(await rowsOfTheLearnerState()).toEqual(before)
  })
})
