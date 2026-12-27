import { assert, describe, expect, it } from 'vitest'
import {
  choiceIdOf,
  dueAtsOf,
  dueWordsOf,
  firstRecallAt,
  lateFirstRecallAt,
  learningWorld,
  lemmaOf,
  lessonStudiedAt,
  raceForThePlayer,
  refusalOf,
  secondLearningStepAt,
  secondRecallAt,
  wordIds,
} from './learningRoutes.testSupport'

describe('the learning routes', () => {
  const world = learningWorld()
  const {
    send,
    signUp,
    readLearner,
    readReviews,
    answer,
    answered,
    studyLessonOne,
    answerEvery,
    dueReviewOf,
    recalled,
    recognizeEvery,
    seedTheFirstRecall,
    seedTheLastSecondRecall,
  } = world

  describe('the answer route', () => {
    it('grades a typed answer one letter off as a near-miss and rates nothing', async () => {
      const player = await seedTheFirstRecall()

      const nearMiss = await answered(player, 'lesson-1-2', 'scool')

      expect(nearMiss).toEqual({ verdict: { kind: 'nearMiss' } })
      expect(dueWordsOf((await readReviews(player)).due)).toContain(
        `lesson-1-2 recall ${firstRecallAt}`,
      )
    })

    it('rates the right answer after a near-miss Hard', async () => {
      const player = await seedTheFirstRecall()
      await answered(player, 'lesson-1-2', 'scool')

      const { verdict } = await answered(player, 'lesson-1-2', 'School ')

      expect(verdict.kind === 'correct' && verdict.dueAt).toBe('2026-11-20T09:10:00.000Z')
    })

    it('answers a wrong answer with the correct form, due again at the relearning step', async () => {
      const player = await seedTheFirstRecall()

      const { verdict } = await answered(player, 'lesson-1-1', 'house')

      expect(verdict).toEqual({
        kind: 'wrong',
        word: 'home',
        gloss: 'hogar',
        dueAt: '2026-11-12T09:20:00.000Z',
        stableWordCount: 0,
        retainedWordCount: 0,
      })
    })

    it('answers a wrong answer under none with the definition beside the correct form', async () => {
      const player = await seedTheFirstRecall()
      await send(player, 'PUT', '/player/scaffold', { scaffold: 'none' })

      const { verdict } = await answered(player, 'lesson-1-1', 'house')

      assert(verdict.kind === 'wrong')
      expect([verdict.word, verdict.gloss]).toEqual(['home', 'the place where you live'])
    })

    it('grades an empty answer wrong', async () => {
      const player = await seedTheFirstRecall()

      const { verdict } = await answered(player, 'lesson-1-1', '')

      expect(verdict.kind).toBe('wrong')
    })

    it('answers a right recall with the whole frame its review showed', async () => {
      const player = await seedTheFirstRecall()
      await readReviews(player)

      const { verdict } = await answered(player, 'lesson-1-2', 'school')

      expect(verdict).toMatchObject({ kind: 'correct', frame: "We're at school." })
    })

    it('answers a wrong recall with the whole frame its review showed', async () => {
      const player = await seedTheFirstRecall()
      await readReviews(player)

      const { verdict } = await answered(player, 'lesson-1-1', 'house')

      expect(verdict).toMatchObject({ kind: 'wrong', frame: 'This is my home.' })
    })

    it('leaves the frame out of a near-miss, though its review showed one', async () => {
      const player = await seedTheFirstRecall()
      await readReviews(player)

      const nearMiss = await answered(player, 'lesson-1-2', 'scool')

      expect(nearMiss).toEqual({ verdict: { kind: 'nearMiss' } })
    })

    it('leaves the frame out of a right recall no read showed', async () => {
      const player = await seedTheFirstRecall()

      const { verdict } = await answered(player, 'lesson-1-2', 'school')

      expect([verdict.kind, 'frame' in verdict]).toEqual(['correct', false])
    })

    it('leaves the frame out of a right recognition, though its review showed one', async () => {
      const player = await studyLessonOne()
      const recognition = await dueReviewOf(player, 'lesson-1-5')

      const { verdict } = await answered(
        player,
        'lesson-1-5',
        choiceIdOf(recognition, 'lesson-1-5'),
      )

      expect([verdict.kind, 'frame' in verdict]).toEqual(['correct', false])
    })

    it('grades a recognition by the choice chosen', async () => {
      const player = await studyLessonOne()
      const recognition = await dueReviewOf(player, 'lesson-1-5')

      const { verdict } = await answered(
        player,
        'lesson-1-5',
        choiceIdOf(recognition, 'lesson-1-4'),
      )

      expect(verdict).toEqual({
        kind: 'wrong',
        word: 'food',
        gloss: 'comida',
        dueAt: '2026-11-10T09:01:00.000Z',
        stableWordCount: 0,
        retainedWordCount: 0,
      })
    })

    it('refuses a recognition answer that is none of its choice ids and rates nothing', async () => {
      const player = await studyLessonOne()

      const refusal = await refusalOf(await answer(player, 'lesson-1-5', 'lesson-1-5'))

      expect(refusal).toEqual({ status: 409, body: { kind: 'UnknownChoice' } })
      expect(dueWordsOf((await readReviews(player)).due)).toContain(
        `lesson-1-5 recognition ${lessonStudiedAt}`,
      )
    })

    it('serializes two concurrent answers to one card', async () => {
      const player = await studyLessonOne()
      const recognition = await dueReviewOf(player, 'lesson-1-2')

      const raceEnd = await raceForThePlayer(world, async (app) =>
        app.request('/reviews/lesson-1-2/answer', {
          method: 'POST',
          headers: { cookie: player.cookie, 'content-type': 'application/json' },
          body: JSON.stringify({ answer: choiceIdOf(recognition, 'lesson-1-2') }),
        }),
      )

      expect(raceEnd).toEqual({ hasWaited: true, statuses: [200, 409] })
    })

    it('refuses a word the player holds no card of', async () => {
      const player = await signUp()

      expect(await refusalOf(await answer(player, 'lesson-1-1', 'home'))).toEqual({
        status: 409,
        body: { kind: 'WordNotHeld' },
      })
    })

    it('refuses a word no lesson holds', async () => {
      const player = await studyLessonOne()

      expect(await refusalOf(await answer(player, 'home', 'home'))).toEqual({
        status: 409,
        body: { kind: 'UnknownWord' },
      })
    })

    it('refuses an answer to a card not yet due', async () => {
      const player = await studyLessonOne()
      const recognition = await dueReviewOf(player, 'lesson-1-1')
      await answered(player, 'lesson-1-1', choiceIdOf(recognition, 'lesson-1-1'))
      world.clock.setTo('2026-11-10T09:05:00Z')

      expect(await refusalOf(await answer(player, 'lesson-1-1', 'home'))).toEqual({
        status: 409,
        body: { kind: 'ReviewNotDue' },
      })
    })

    it('answers 400 for an answer above 100 characters', async () => {
      const player = await seedTheFirstRecall()

      const response = await answer(player, 'lesson-1-1', 'h'.repeat(101))

      expect(response.status).toBe(400)
    })
  })

  describe('lesson 1 from its study to its retention', () => {
    it('steps every card as the worked example of ADR 036 does, the first recall answered late', async () => {
      const player = await studyLessonOne()
      const firstRead = await readReviews(player)
      const firstRecognitions = await recognizeEvery(player)
      world.clock.setTo(secondLearningStepAt)
      const secondRecognitions = await recognizeEvery(player)
      world.clock.setTo(firstRecallAt)
      const recallRead = await readReviews(player)
      world.clock.setTo(lateFirstRecallAt)
      const firstRecalls = await answerEvery(player, lemmaOf)

      expect(dueWordsOf(firstRead.due)).toEqual(
        wordIds.map((wordId) => `${wordId} recognition ${lessonStudiedAt}`),
      )
      expect(dueAtsOf(firstRecognitions)).toEqual(wordIds.map(() => secondLearningStepAt))
      expect(dueAtsOf(secondRecognitions)).toEqual(wordIds.map(() => firstRecallAt))
      expect(dueWordsOf(recallRead.due)).toEqual(
        wordIds.map((wordId) => `${wordId} recall ${firstRecallAt}`),
      )
      expect(dueAtsOf(firstRecalls)).toEqual(wordIds.map(() => secondRecallAt))
    })

    it('retains every word but the last before its second recall', async () => {
      const player = await seedTheLastSecondRecall()

      const { lessons } = await readLearner(player)

      expect(lessons[0]?.words.map(({ standing }) => standing)).toEqual([
        'retained',
        'retained',
        'retained',
        'retained',
        'hold',
      ])
    })

    it('answers the retained words on the learner read', async () => {
      const player = await seedTheLastSecondRecall()

      const { learning } = await readLearner(player)

      expect(learning.retainedWords).toEqual({ count: 4, total: 5 })
    })

    it('moves the retained words past the lesson a review retained', async () => {
      const player = await seedTheLastSecondRecall()

      await recalled(player, 'lesson-1-5')

      const { learning } = await readLearner(player)
      expect(learning.retainedWords).toBeNull()
    })

    it('answers no retained words before the first lesson', async () => {
      const player = await signUp()

      const { learning } = await readLearner(player)

      expect(learning.retainedWords).toBeNull()
    })

    it('names the lesson the second recall retained, with the words the learner holds', async () => {
      const player = await seedTheLastSecondRecall()

      const { verdict } = await recalled(player, 'lesson-1-5')

      expect(verdict).toEqual({
        kind: 'correct',
        word: 'food',
        gloss: 'comida',
        dueAt: '2027-01-08T15:00:00.000Z',
        stableWordCount: 5,
        retainedWordCount: 5,
        retainedLesson: {
          lessonId: 'lesson-1',
          words: ['home', 'school', 'work', 'money', 'food'],
        },
        frame: 'We have food for you.',
      })
    })
  })
})
