import type { PlayerId } from '#player/PlayerId'
import { ok } from '#Result'
import type { RetainedLesson } from '../domain/RetainedLesson'
import type { RetainedLessonRepository } from '../domain/RetainedLessonRepository'

export type PlayerRetainedLesson = {
  readonly playerId: PlayerId
  readonly lesson: RetainedLesson
}

const byRetainedAt = (left: RetainedLesson, right: RetainedLesson): number =>
  left.retainedAt.epochMilliseconds - right.retainedAt.epochMilliseconds ||
  (left.lessonId < right.lessonId ? -1 : Number(left.lessonId > right.lessonId))

export const inMemoryRetainedLessons = (
  existing: ReadonlyArray<PlayerRetainedLesson>,
): RetainedLessonRepository => {
  const stored = [...existing]
  return {
    retainedLessonsOf: async (playerId) =>
      ok(
        stored
          .filter((held) => held.playerId === playerId)
          .map(({ lesson }) => lesson)
          .sort(byRetainedAt),
      ),
    save: async (playerId, lesson) => {
      const isStored = stored.some(
        (held) => held.playerId === playerId && held.lesson.lessonId === lesson.lessonId,
      )
      if (!isStored) {
        stored.push({ playerId, lesson })
      }
      return ok(undefined)
    },
  }
}
