import { assert, describe, expect, it } from 'vitest'
import {
  firstRecallAt,
  learningWorld,
  type Player,
  refusalOf,
  runSql,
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

    it('grades a typed sentence of a player with no town', async () => {
      const player = await comparedSchool()
      await runSql('DELETE FROM towns')

      const { verdict } = await graded(player, 'lesson-1-2', 'close')

      expect(verdict.kind).toBe('close')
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
