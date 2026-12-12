import type { ReviewAnswer } from '@mygame/contracts'
import { beforeEach, describe, expect, it } from 'vitest'
import { createApp } from '#app'
import { bandLessonFixtures } from './heldOutWords.testSupport'
import {
  learningWorld,
  lessonStudiedAt,
  type Player,
  runSql,
  secondRecallAt,
  seedEveryCardRecalledOnce,
  stringsIn,
} from './learningRoutes.testSupport'

describe('the learning routes', () => {
  const world = learningWorld()
  const { signUpWithATown, readTown, readReviews, answered } = world

  describe('the holdout', () => {
    const { libraryWithBandLesson } = bandLessonFixtures(world)

    beforeEach(() => {
      world.app = createApp({
        ...world.server,
        clock: world.clock,
        lessons: libraryWithBandLesson(),
      })
    })

    const holdOutSay = async (): Promise<Player> => {
      const player = await signUpWithATown()
      world.clock.setTo(lessonStudiedAt)
      await runSql(
        `INSERT INTO band_starts (player_id, band, started_at) SELECT id, 1, '${lessonStudiedAt}' FROM players`,
      )
      await runSql(
        "INSERT INTO held_out_words (player_id, band, headword) SELECT id, 1, 'say' FROM players",
      )
      return player
    }

    const enterTheOtherWords = (): Promise<void> =>
      runSql(
        `INSERT INTO cards (player_id, word_id, state, step, entered_at)
         SELECT players.id, word_id, 'learning', 0, '${lessonStudiedAt}'
         FROM players, unnest(ARRAY['word-time', 'word-year', 'word-think', 'word-come']) AS word_id`,
      )

    it('never reads a held-out word', async () => {
      const player = await holdOutSay()
      await enterTheOtherWords()

      const town = await readTown(player)

      const readWords = town.lessons
        .find(({ id }) => id === 'lesson-fixture-holdout')
        ?.words.flatMap(({ reading }) => (reading === null ? [] : [reading.word]))
      const heldOutContent = stringsIn(town.lessons).filter((text) =>
        ['say', 'gloss of say', 'definition of say', 'They say it.'].includes(text),
      )
      expect([readWords, heldOutContent]).toEqual([['time', 'year', 'think', 'come'], []])
    })

    it('counts no held-out word among the words a lesson enters into learning', async () => {
      const player = await holdOutSay()

      const { lessons } = await readTown(player)

      const lesson = lessons.find(({ id }) => id === 'lesson-fixture-holdout')
      expect(lesson?.enteringWordCount).toBe(4)
    })

    it("leaves a held-out word out of the retained lesson's words", async () => {
      const player = await holdOutSay()
      await enterTheOtherWords()
      const headwordOf = (wordId: string): string => wordId.replace('word-', '')
      const recallTheBandLesson = async (): Promise<ReadonlyArray<ReviewAnswer>> => {
        const answers: Array<ReviewAnswer> = []
        for (const review of (await readReviews(player)).due) {
          answers.push(await answered(player, review.wordId, headwordOf(review.wordId)))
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
        { lessonId: 'lesson-fixture-holdout', words: ['time', 'year', 'think', 'come'] },
      ])
    })

    it('offers no held-out gloss among the recognition choices', async () => {
      const player = await holdOutSay()
      await enterTheOtherWords()

      const { due } = await readReviews(player)

      expect(stringsIn(due)).not.toContain('gloss of say')
    })
  })
})
