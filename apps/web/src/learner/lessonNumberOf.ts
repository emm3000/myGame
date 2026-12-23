import type { Lesson } from './Lesson'

export const lessonNumberOf = (lessonId: string, lessons: ReadonlyArray<Lesson>): number =>
  lessons.findIndex(({ id }) => id === lessonId) + 1
