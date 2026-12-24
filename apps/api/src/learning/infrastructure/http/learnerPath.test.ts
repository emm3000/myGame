import type { LearnerOverview } from '@mygame/contracts'
import { assert, beforeEach, describe, expect, it } from 'vitest'
import { learningWorld, type Player, runSql } from './learningRoutes.testSupport'

const studiedAt = '2026-12-16T09:00:00Z'

describe('the path on the learner read', () => {
  const world = learningWorld()
  const { signUp, readLearner, readReviews, startLesson } = world

  beforeEach(() => {
    world.clock.setTo(studiedAt)
  })

  const wordIdsUpTo = (lessonId: string): ReadonlyArray<string> => {
    const lessons = world.server.lessons.lessons()
    const last = lessons.findIndex(({ id }) => id === lessonId)
    return lessons.slice(0, last + 1).flatMap(({ words }) => words.map(({ id }) => id))
  }

  const holdReviewedCards = (
    wordIds: ReadonlyArray<string>,
    reviewedAt: string,
    stability: number,
  ): Promise<void> =>
    runSql(
      `INSERT INTO cards (player_id, word_id, state, stability, difficulty, last_review_at, last_rating, entered_at)
       SELECT players.id, word_id, 'review', ${stability}, 5, '${reviewedAt}', 'good', '${studiedAt}'
       FROM players, unnest(ARRAY['${wordIds.join("', '")}']) AS word_id`,
    )

  const topicOf = ({ lessons }: LearnerOverview, lessonId: string): string | undefined =>
    lessons.find(({ id }) => id === lessonId)?.topic

  it('answers lesson 67 as dayToDay and lesson 68 as work', async () => {
    const learner = await readLearner(await signUp())

    expect([topicOf(learner, 'lesson-67'), topicOf(learner, 'lesson-68')]).toEqual([
      'dayToDay',
      'work',
    ])
  })

  it('names the lesson of each open text', async () => {
    const player = await signUp()
    await holdReviewedCards(wordIdsUpTo('lesson-36'), '2026-12-18T09:20:00Z', 30)
    world.clock.setTo('2026-12-18T10:00:00Z')

    const { texts } = await readLearner(player)

    expect(texts).toEqual([
      { id: 'text-2', title: 'Free Time', fromLessonId: 'lesson-36' },
      { id: 'text-1', title: 'A New Course', fromLessonId: 'lesson-31' },
    ])
  })

  it('names the lesson of the text beside the lesson to study', async () => {
    const player = await signUp()
    await holdReviewedCards(wordIdsUpTo('lesson-31'), '2026-12-18T09:20:00Z', 30)
    world.clock.setTo('2026-12-18T10:00:00Z')

    const { nextStep } = await readLearner(player)

    expect(nextStep).toEqual({
      kind: 'lessonToStudy',
      lessonId: 'lesson-32',
      text: { id: 'text-1', title: 'A New Course', fromLessonId: 'lesson-31' },
    })
  })

  describe('the reviews step', () => {
    const reviewsStepOf = async (
      player: Player,
    ): Promise<Extract<LearnerOverview['nextStep'], { readonly kind: 'reviews' }>> => {
      const { nextStep } = await readLearner(player)
      assert(nextStep.kind === 'reviews')
      return nextStep
    }

    it('names the first lesson that holds a word to enter', async () => {
      const player = await signUp()
      await startLesson(player, 'lesson-1')

      expect(await reviewsStepOf(player)).toEqual({
        kind: 'reviews',
        count: 5,
        formats: { recognition: 5, recall: 0, sentence: 0 },
        readFirst: ['lesson-1'],
        lessonId: 'lesson-2',
      })
    })

    it('counts each format as often as the reviews ask it', async () => {
      const player = await signUp()
      await startLesson(player, 'lesson-1')
      const wordIdsOfLessonTwo = wordIdsUpTo('lesson-2').slice(wordIdsUpTo('lesson-1').length)
      await holdReviewedCards(wordIdsOfLessonTwo.slice(0, 2), '2026-12-18T09:20:00Z', 1)
      await holdReviewedCards(wordIdsOfLessonTwo.slice(2, 3), '2026-12-18T09:20:00Z', 7)
      world.clock.setTo('2026-12-30T09:20:00Z')

      const { due } = await readReviews(player)
      const { count, formats } = await reviewsStepOf(player)

      expect(due.map(({ mode }) => mode).sort()).toEqual([
        ...Array(2).fill('recall'),
        ...Array(5).fill('recognition'),
        'sentence',
      ])
      expect({ count, formats }).toEqual({
        count: 8,
        formats: { recognition: 5, recall: 2, sentence: 1 },
      })
    })

    it('names the first one past the bands placed out', async () => {
      const player = await signUp()
      await runSql(
        `INSERT INTO placements (player_id, kind, decided_at) SELECT id, 'taken', '${studiedAt}' FROM players`,
      )
      await runSql(
        `INSERT INTO placement_scores (player_id, band, score, taken_at) SELECT id, 1, 30, '${studiedAt}' FROM players`,
      )
      await holdReviewedCards(wordIdsUpTo('lesson-16'), '2026-12-18T09:20:00Z', 1)
      world.clock.setTo('2026-12-19T09:20:00Z')

      expect((await reviewsStepOf(player)).lessonId).toBe('lesson-27')
    })

    it('names none when every word holds a card', async () => {
      const player = await signUp()
      await holdReviewedCards(wordIdsUpTo('lesson-100'), '2026-12-18T09:20:00Z', 1)
      world.clock.setTo('2026-12-19T09:20:00Z')

      expect((await reviewsStepOf(player)).lessonId).toBeNull()
    })
  })

  describe('the English word outside its review', () => {
    const schoolOf = async (player: Player): Promise<string | null | undefined> =>
      (await readLearner(player)).lessons[0]?.words.find(({ wordId }) => wordId === 'lesson-1-2')
        ?.word

    const schoolAt = (player: Player, instant: string): Promise<string | null | undefined> => {
      world.clock.setTo(instant)
      return schoolOf(player)
    }

    it('shows a word never reviewed, with a card or without one', async () => {
      const player = await signUp()
      const beforeItsLesson = await schoolOf(player)
      await startLesson(player, 'lesson-1')

      expect([beforeItsLesson, await schoolOf(player)]).toEqual(['school', 'school'])
    })

    it('shows a word exactly 8 hours from its review, and answers null a second nearer', async () => {
      const player = await signUp()
      await holdReviewedCards(['lesson-1-2'], '2026-12-18T09:20:00Z', 0.6598)

      expect([
        await schoolAt(player, '2026-12-19T01:20:00Z'),
        await schoolAt(player, '2026-12-19T01:20:01Z'),
      ]).toEqual(['school', null])
    })

    it('shows a word missed at its last review until it is due, then answers null', async () => {
      const player = await signUp()
      await runSql(
        `INSERT INTO cards (player_id, word_id, state, step, stability, difficulty, last_review_at, last_rating, entered_at)
         SELECT id, 'lesson-1-2', 'relearning', 0, 0.6077, 6.4, '2026-12-18T09:10:00Z', 'again', '${studiedAt}' FROM players`,
      )

      expect([
        await schoolAt(player, '2026-12-18T09:19:59Z'),
        await schoolAt(player, '2026-12-18T09:20:00Z'),
      ]).toEqual(['school', null])
    })
  })
})
