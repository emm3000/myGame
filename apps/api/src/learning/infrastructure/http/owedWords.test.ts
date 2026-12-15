import type { ReviewAnswer } from '@mygame/contracts'
import { beforeEach, describe, expect, it } from 'vitest'
import { createApp } from '#app'
import {
  learningWorld,
  lessonStudiedAt,
  type Player,
  runSql,
  secondRecallAt,
  seedEveryCardRecalledOnce,
  stringsIn,
  typedAnswerOf,
} from './learningRoutes.testSupport'
import { bandLessonFixtures } from './owedWords.testSupport'

describe('the learning routes', () => {
  const world = learningWorld()
  const { signUpWithATown, readReviews, answered } = world

  describe('an owed word', () => {
    const { libraryWithBandLesson } = bandLessonFixtures(world)

    beforeEach(() => {
      world.app = createApp({
        ...world.server,
        clock: world.clock,
        lessons: libraryWithBandLesson(),
      })
    })

    const oweSay = async (): Promise<Player> => {
      const player = await signUpWithATown()
      world.clock.setTo(lessonStudiedAt)
      await runSql(
        `INSERT INTO band_starts (player_id, band, started_at) SELECT id, 1, '${lessonStudiedAt}' FROM players`,
      )
      return player
    }

    const enterTheOtherWords = (): Promise<void> =>
      runSql(
        `INSERT INTO cards (player_id, word_id, state, step, entered_at)
         SELECT players.id, word_id, 'learning', 0, '${lessonStudiedAt}'
         FROM players, unnest(ARRAY['word-time', 'word-year', 'word-think', 'word-come']) AS word_id`,
      )

    it("leaves an owed word out of the retained lesson's words", async () => {
      const player = await oweSay()
      await enterTheOtherWords()
      const headwordOf = (wordId: string): string => wordId.replace('word-', '')
      const recallTheBandLesson = async (): Promise<ReadonlyArray<ReviewAnswer>> => {
        const answers: Array<ReviewAnswer> = []
        for (const review of (await readReviews(player)).due) {
          const sentence = typedAnswerOf(review, headwordOf(review.wordId))
          answers.push(await answered(player, review.wordId, sentence))
        }
        return answers
      }
      await seedEveryCardRecalledOnce()
      world.clock.setTo(secondRecallAt)

      const retained = (await recallTheBandLesson()).flatMap(({ verdict }) =>
        verdict.kind === 'correct' && verdict.retainedLesson !== null
          ? [verdict.retainedLesson]
          : [],
      )

      expect(retained).toEqual([
        { lessonId: 'lesson-fixture-owed', words: ['time', 'year', 'think', 'come'] },
      ])
    })

    it("offers no owed word's gloss among the recognition choices", async () => {
      const player = await oweSay()
      await enterTheOtherWords()

      const { due } = await readReviews(player)

      expect(stringsIn(due)).not.toContain('gloss of say')
    })
  })
})
