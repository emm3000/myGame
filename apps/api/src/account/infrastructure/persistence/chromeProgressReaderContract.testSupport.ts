import type { ChromeProgressReader, LessonId, PlayerId, WordId } from '@mygame/domain'
import { describe, expect, it } from 'vitest'

export type ChromeProgressFixture = {
  readonly progress: ChromeProgressReader
  readonly signUp: (playerId: PlayerId) => Promise<void>
  readonly holdCard: (playerId: PlayerId, wordId: WordId) => Promise<void>
  readonly retainLesson: (playerId: PlayerId, lessonId: LessonId) => Promise<void>
}

const ana = '00000000-0000-4000-8000-000000000001'
const bruno = '00000000-0000-4000-8000-000000000002'

export const chromeProgressReaderContract = (
  adapter: string,
  arrange: () => Promise<ChromeProgressFixture>,
): void => {
  describe(`${adapter} as the chrome progress`, () => {
    it('answers the cards the player holds, in word id order', async () => {
      const { progress, signUp, holdCard } = await arrange()
      await signUp(ana)
      await holdCard(ana, 'lesson-2-1')
      await holdCard(ana, 'lesson-1-1')

      expect((await progress.chromeProgressOf(ana))?.cards).toEqual([
        { wordId: 'lesson-1-1' },
        { wordId: 'lesson-2-1' },
      ])
    })

    it('answers the lessons the player has retained, in lesson id order', async () => {
      const { progress, signUp, retainLesson } = await arrange()
      await signUp(ana)
      await retainLesson(ana, 'lesson-2')
      await retainLesson(ana, 'lesson-1')

      expect((await progress.chromeProgressOf(ana))?.retainedLessons).toEqual([
        { lessonId: 'lesson-1' },
        { lessonId: 'lesson-2' },
      ])
    })

    it('answers an empty progress for a player who holds nothing', async () => {
      const { progress, signUp } = await arrange()
      await signUp(ana)

      expect(await progress.chromeProgressOf(ana)).toEqual({
        cards: [],
        retainedLessons: [],
      })
    })

    it("leaves out another player's cards and retained lessons", async () => {
      const { progress, signUp, holdCard, retainLesson } = await arrange()
      await signUp(ana)
      await signUp(bruno)
      await holdCard(bruno, 'lesson-1-1')
      await retainLesson(bruno, 'lesson-1')

      expect(await progress.chromeProgressOf(ana)).toEqual({
        cards: [],
        retainedLessons: [],
      })
    })

    it('answers no progress for a player with no account', async () => {
      const { progress } = await arrange()

      expect(await progress.chromeProgressOf(ana)).toBeUndefined()
    })
  })
}
