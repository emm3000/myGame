import {
  Instant,
  type PlayerId,
  type RetainedLesson,
  type RetainedLessonRepository,
} from '@mygame/domain'
import { describe, expect, it } from 'vitest'

export type RetainedLessonRepositoryFixture = {
  readonly retainedLessons: RetainedLessonRepository
  readonly registerPlayers: (playerIds: ReadonlyArray<PlayerId>) => Promise<void>
}

const ana = '00000000-0000-4000-8000-000000000001'
const bruno = '00000000-0000-4000-8000-000000000002'

const lessonOneRetained: RetainedLesson = {
  lessonId: 'lesson-1',
  retainedAt: Instant.fromEpochMilliseconds(Date.parse('2026-11-23T09:10:00Z')),
}

const lessonTwoRetained: RetainedLesson = {
  lessonId: 'lesson-2',
  retainedAt: Instant.fromEpochMilliseconds(Date.parse('2026-11-30T09:10:00Z')),
}

export const retainedLessonRepositoryContract = (
  adapterName: string,
  arrange: () => Promise<RetainedLessonRepositoryFixture>,
): void => {
  describe(`${adapterName} as a RetainedLessonRepository`, () => {
    it('answers no lesson for a player who retained none', async () => {
      const { retainedLessons, registerPlayers } = await arrange()
      await registerPlayers([ana])

      expect(await retainedLessons.retainedLessonsOf(ana)).toEqual({ ok: true, value: [] })
    })

    it('reads back the lessons a player retained in the order they were retained', async () => {
      const { retainedLessons, registerPlayers } = await arrange()
      await registerPlayers([ana])

      await retainedLessons.save(ana, lessonTwoRetained)
      await retainedLessons.save(ana, lessonOneRetained)

      expect(await retainedLessons.retainedLessonsOf(ana)).toEqual({
        ok: true,
        value: [lessonOneRetained, lessonTwoRetained],
      })
    })

    it('keeps the first instant of a lesson saved twice', async () => {
      const { retainedLessons, registerPlayers } = await arrange()
      await registerPlayers([ana])
      await retainedLessons.save(ana, lessonOneRetained)

      await retainedLessons.save(ana, {
        ...lessonOneRetained,
        retainedAt: lessonTwoRetained.retainedAt,
      })

      expect(await retainedLessons.retainedLessonsOf(ana)).toEqual({
        ok: true,
        value: [lessonOneRetained],
      })
    })

    it('keeps the retained lessons of one player from another', async () => {
      const { retainedLessons, registerPlayers } = await arrange()
      await registerPlayers([ana, bruno])

      await retainedLessons.save(ana, lessonOneRetained)

      expect(await retainedLessons.retainedLessonsOf(bruno)).toEqual({ ok: true, value: [] })
    })
  })
}
