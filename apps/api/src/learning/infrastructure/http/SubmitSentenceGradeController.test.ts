import { assert, describe, expect, it } from 'vitest'
import {
  firstRecallAt,
  learningWorld,
  loggedFramesOf,
  type Player,
  pendingFramesOf,
  raceForThePlayer,
  refusalOf,
  replaceTheShownFrameOf,
  secondRecallAt,
} from './learningRoutes.testSupport'

const comparisonOfSchool = {
  word: 'school',
  frame: [
    { text: "We're", isMissed: false },
    { text: ' ', isMissed: false },
    { text: 'at', isMissed: true },
    { text: ' ', isMissed: false },
    { text: 'school', isMissed: false },
    { text: '.', isMissed: false },
  ],
  typed: [
    { text: 'we’re', isExtra: false },
    { text: ' ', isExtra: false },
    { text: 'in', isExtra: true },
    { text: ' ', isExtra: false },
    { text: 'school', isExtra: false },
  ],
}

type RequestOn = Parameters<typeof raceForThePlayer>[1]

const readBy =
  ({ cookie }: Player): RequestOn =>
  async (app) =>
    app.request('/reviews', { headers: { cookie } })

const answerBy =
  ({ cookie }: Player): RequestOn =>
  async (app) =>
    app.request('/reviews/lesson-1-2/answer', {
      method: 'POST',
      headers: { cookie, 'content-type': 'application/json' },
      body: JSON.stringify({ answer: "We're at school." }),
    })

const inTurn = (first: RequestOn, second: RequestOn): RequestOn => {
  let requests = 0
  return (app) => {
    requests += 1
    return requests === 1 ? first(app) : second(app)
  }
}

describe('the learning routes', () => {
  const world = learningWorld()
  const {
    answer,
    answered,
    grade,
    graded,
    hint,
    dueReviewOf,
    readReviews,
    seedTheFirstRecall,
    seedTheFirstSentenceRecall,
  } = world

  const readToTheFirstSentenceRecall = async (): Promise<Player> => {
    const player = await seedTheFirstSentenceRecall()
    await readReviews(player)
    return player
  }

  const comparedSchool = async (): Promise<Player> => {
    const player = await readToTheFirstSentenceRecall()
    await answered(player, 'lesson-1-2', 'we’re in school')
    return player
  }

  describe('a sentence recall', () => {
    it('is served with its gloss and gapped frame, and no comparison before it is typed', async () => {
      const player = await seedTheFirstSentenceRecall()

      const review = await dueReviewOf(player, 'lesson-1-2')

      expect(review).toMatchObject({ mode: 'sentence', gloss: 'escuela', comparison: null })
      assert(review.mode === 'sentence')
      expect(review.gappedFrame.map(({ text }) => text).join('')).toBe("We're at ____.")
    })

    it('answers correct for the same sentence, whatever its capitals and marks', async () => {
      const player = await readToTheFirstSentenceRecall()

      const { verdict } = await answered(player, 'lesson-1-2', 'we’re at school')

      expect(verdict).toMatchObject({
        kind: 'correct',
        word: 'school',
        dueAt: '2027-01-08T15:00:00.000Z',
        retainedWordCount: 1,
      })
    })

    it('answers the whole frame of the same sentence, as the content writes it', async () => {
      const player = await readToTheFirstSentenceRecall()

      const { verdict } = await answered(player, 'lesson-1-2', 'we’re at school')

      expect(verdict).toMatchObject({ kind: 'correct', frame: "We're at school." })
    })

    it('answers the whole frame of the same sentence after a hint too', async () => {
      const player = await readToTheFirstSentenceRecall()
      await hint(player, 'lesson-1-2')

      const { verdict } = await answered(player, 'lesson-1-2', 'we’re at school')

      expect(verdict).toMatchObject({
        kind: 'correct',
        dueAt: '2026-12-25T15:00:00.000Z',
        frame: "We're at school.",
      })
    })

    it('answers a comparison for a different sentence', async () => {
      const player = await readToTheFirstSentenceRecall()

      const { verdict } = await answered(player, 'lesson-1-2', 'we’re in school')

      expect(verdict).toEqual({ kind: 'comparison', ...comparisonOfSchool })
    })

    it('is served with its comparison while the typed sentence waits, still due', async () => {
      const player = await comparedSchool()

      expect(await dueReviewOf(player, 'lesson-1-2')).toMatchObject({
        mode: 'sentence',
        dueAt: secondRecallAt,
        comparison: comparisonOfSchool,
      })
    })

    it('refuses another sentence while one waits for its grade', async () => {
      const player = await comparedSchool()

      expect(await refusalOf(await answer(player, 'lesson-1-2', "We're at school."))).toEqual({
        status: 409,
        body: { kind: 'SentenceAwaitingGrade' },
      })
    })

    it('refuses a hint while a typed sentence waits for its grade', async () => {
      const player = await comparedSchool()

      expect(await refusalOf(await hint(player, 'lesson-1-2'))).toEqual({
        status: 409,
        body: { kind: 'SentenceAwaitingGrade' },
      })
    })

    it('refuses a sentence for a review no read has shown', async () => {
      const player = await seedTheFirstSentenceRecall()

      expect(await refusalOf(await answer(player, 'lesson-1-2', "We're at school."))).toEqual({
        status: 409,
        body: { kind: 'FrameNotShown' },
      })
    })
  })

  describe('a sentence recall whose stored sentence its word no longer has', () => {
    it('is rated for the current sentence once a read shows it', async () => {
      const player = await readToTheFirstSentenceRecall()
      await hint(player, 'lesson-1-2')
      await replaceTheShownFrameOf('lesson-1-2')
      await readReviews(player)

      const response = await answer(player, 'lesson-1-2', "We're at school.")

      expect([response.status, await response.json()]).toMatchObject([
        200,
        {
          verdict: {
            kind: 'correct',
            frame: "We're at school.",
            dueAt: '2027-01-08T15:00:00.000Z',
          },
        },
      ])
    })

    it('is rated once when its answer waits for the read that replaces the sentence', async () => {
      const player = await readToTheFirstSentenceRecall()
      await replaceTheShownFrameOf('lesson-1-2')

      const raceEnd = await raceForThePlayer(world, inTurn(readBy(player), answerBy(player)))

      expect(raceEnd).toEqual({ hasWaited: true, statuses: [200, 200] })
      expect(await loggedFramesOf('lesson-1-2')).toEqual(["We're at ____."])
    })

    it('is refused unrated when its answer comes before the read that replaces the sentence', async () => {
      const player = await readToTheFirstSentenceRecall()
      await replaceTheShownFrameOf('lesson-1-2')

      const raceEnd = await raceForThePlayer(world, inTurn(answerBy(player), readBy(player)))

      expect(raceEnd).toEqual({ hasWaited: true, statuses: [409, 200] })
      expect(await loggedFramesOf('lesson-1-2')).toEqual([])
      expect(await pendingFramesOf('lesson-1-2')).toEqual(["We're at ____."])
    })
  })

  describe('the grade route', () => {
    it('answers close with what a wrong answer carries, due weeks later', async () => {
      const player = await comparedSchool()

      const { verdict } = await graded(player, 'lesson-1-2', 'close')

      expect(verdict).toEqual({
        kind: 'close',
        word: 'school',
        gloss: 'escuela',
        dueAt: '2026-12-25T15:00:00.000Z',
        stableWordCount: 5,
        retainedWordCount: 0,
      })
    })

    it('answers wrong for a missed word, due again at the relearning step', async () => {
      const player = await comparedSchool()

      const { verdict } = await graded(player, 'lesson-1-2', 'missed')

      expect(verdict).toMatchObject({
        kind: 'wrong',
        word: 'school',
        dueAt: '2026-11-23T15:10:00.000Z',
        stableWordCount: 4,
      })
    })

    it('leaves the frame out of a missed word, whose comparison showed it', async () => {
      const player = await comparedSchool()

      const { verdict } = await graded(player, 'lesson-1-2', 'missed')

      expect([verdict.kind, 'frame' in verdict]).toEqual(['wrong', false])
    })

    it('refuses a grade while no typed sentence waits', async () => {
      const player = await readToTheFirstSentenceRecall()

      expect(await refusalOf(await grade(player, 'lesson-1-2', 'close'))).toEqual({
        status: 409,
        body: { kind: 'NoSentenceToGrade' },
      })
    })

    it('refuses a second grade, since the first rated the review', async () => {
      const player = await comparedSchool()
      await graded(player, 'lesson-1-2', 'close')

      expect(await refusalOf(await grade(player, 'lesson-1-2', 'missed'))).toEqual({
        status: 409,
        body: { kind: 'ReviewNotDue' },
      })
    })

    it('refuses a grade of a recall', async () => {
      const player = await seedTheFirstRecall()
      expect((await dueReviewOf(player, 'lesson-1-2')).dueAt).toBe(firstRecallAt)

      expect(await refusalOf(await grade(player, 'lesson-1-2', 'close'))).toEqual({
        status: 409,
        body: { kind: 'NoSentenceToGrade' },
      })
    })

    it('answers 400 for a grade that names a rating', async () => {
      const player = await comparedSchool()

      expect((await grade(player, 'lesson-1-2', 'good')).status).toBe(400)
    })

    it('answers 401 to a visitor who is signed out', async () => {
      expect((await grade({ cookie: '' }, 'lesson-1-2', 'close')).status).toBe(401)
    })
  })
})
