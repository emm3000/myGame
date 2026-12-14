import { describe, expect, it } from 'vitest'
import {
  choiceIdOf,
  dueWordsOf,
  learningWorld,
  lessonStudiedAt,
  wordIds,
} from './learningRoutes.testSupport'

describe('the learning routes', () => {
  const world = learningWorld()
  const { readLearner, readReviews, answered, studyLessonOne, dueReviewOf } = world

  describe('a started lesson', () => {
    it("reads a started lesson's word until its first review", async () => {
      const player = await studyLessonOne()
      const started = await readLearner(player)

      await answered(
        player,
        'lesson-1-1',
        choiceIdOf(await dueReviewOf(player, 'lesson-1-1'), 'lesson-1-1'),
      )

      const reviewed = await readLearner(player)
      expect(started.lessons[0]?.words.map(({ reading }) => reading?.word)).toEqual([
        'home',
        'school',
        'work',
        'money',
        'food',
      ])
      expect(reviewed.lessons[0]?.words.map(({ reading }) => reading?.word)).toEqual([
        undefined,
        'school',
        'work',
        'money',
        'food',
      ])
    })

    it('serves its five cards due at the instant it started', async () => {
      const player = await studyLessonOne()
      world.clock.setTo('2026-11-10T09:01:00Z')

      const { due } = await readReviews(player)

      expect(dueWordsOf(due)).toEqual(
        wordIds.map((wordId) => `${wordId} recognition ${lessonStudiedAt}`),
      )
    })
  })
})
