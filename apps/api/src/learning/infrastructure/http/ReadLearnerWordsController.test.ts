import { type LearnerWords, LearnerWordsSchema } from '@mygame/contracts'
import { Client } from 'pg'
import { describe, expect, it } from 'vitest'
import { learnerRequests } from './learnerRequests.testSupport'
import { databaseUrl, learningWorld, type Player } from './learningRoutes.testSupport'

const school = 'lesson-1-2'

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

describe("the learner's words", () => {
  const world = learningWorld()
  const { send, studyToTheFirstRecall, recalled, answered, readReviews } = world
  const { signUp } = learnerRequests(() => world.app)

  const readWords = (player: Player): Promise<Response> => send(player, 'GET', '/words')

  const wordsOf = async (response: Response): Promise<LearnerWords> => {
    expect(response.status).toBe(200)
    return LearnerWordsSchema.parse(await response.json())
  }

  const missSchoolTwice = async (): Promise<Player> => {
    const player = await studyToTheFirstRecall()
    await answered(player, school, 'money')
    world.clock.setTo('2026-11-12T09:20:00Z')
    await recalled(player, school)
    world.clock.setTo('2026-11-13T09:20:00Z')
    await answered(player, school, 'money')
    world.clock.setTo('2026-11-13T09:30:00Z')
    await recalled(player, school)
    return player
  }

  it('answers a word missed twice as one to work on, and counts the four that are due', async () => {
    const player = await missSchoolTwice()
    world.clock.setTo('2026-11-14T01:00:00Z')

    expect(await wordsOf(await readWords(player))).toEqual({
      words: [
        {
          wordId: school,
          standing: 'recall',
          word: 'school',
          meaning: 'escuela',
          sentence: [
            { text: "We're at ", isReadWord: false },
            { text: 'school', isReadWord: true },
            { text: '.', isReadWord: false },
          ],
        },
      ],
      toWorkOn: [{ wordId: school, missed: 2, of: 6 }],
      toWorkOnKeptCount: 0,
      learnedLast: [],
      keptCounts: { recall: 4, hold: 0, retained: 0 },
    })
  })

  it('sends no word to work on once its review is less than 8 hours away, and counts it', async () => {
    const player = await missSchoolTwice()
    world.clock.setTo('2026-11-14T02:00:00Z')

    expect(await wordsOf(await readWords(player))).toEqual({
      words: [],
      toWorkOn: [],
      toWorkOnKeptCount: 1,
      learnedLast: [],
      keptCounts: { recall: 5, hold: 0, retained: 0 },
    })
  })

  it('refuses a signed-out caller', async () => {
    const response = await readWords({ cookie: '' })

    expect(response.status).toBe(401)
    expect(await response.text()).toBe('')
  })

  it("answers none of another player's words or reviews", async () => {
    await missSchoolTwice()
    const bruno = { cookie: await signUp('bruno@example.com') }
    world.clock.setTo('2026-11-14T01:00:00Z')

    expect(await wordsOf(await readWords(bruno))).toEqual({
      words: [],
      toWorkOn: [],
      toWorkOnKeptCount: 0,
      learnedLast: [],
      keptCounts: { recall: 0, hold: 0, retained: 0 },
    })
  })

  it('reading the words changes no row of cards, review_log or pending_reviews', async () => {
    const player = await missSchoolTwice()
    await readReviews(player)
    const before = await rowsOfTheLearnerState()

    await wordsOf(await readWords(player))

    expect(before.map((rows) => rows.length > 0)).toEqual([true, true, true])
    expect(await rowsOfTheLearnerState()).toEqual(before)
  })
})
