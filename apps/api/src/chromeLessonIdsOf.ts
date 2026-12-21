import type { LessonId, WordId } from '@mygame/domain'
import { readJsonLessonLibrary } from '#content/infrastructure/json/readJsonLessonLibrary'

type ChromeLessonIds = {
  readonly id: LessonId
  readonly wordIds: ReadonlyArray<WordId>
}

export const chromeLessonIdsOf = (contentDirectory: string): ReadonlyArray<ChromeLessonIds> =>
  readJsonLessonLibrary(contentDirectory)
    .chromeLessons()
    .map(({ id, words }) => ({ id, wordIds: words.map((word) => word.id) }))
