import type { WordFrame } from '../frames/domain/WordFrame'

export type LessonId = string

export type WordId = string

export type LaterFrame = WordFrame & {
  readonly fromLessonId: LessonId
}

export type LessonWord = {
  readonly id: WordId
  readonly acceptedForms: readonly [string, ...ReadonlyArray<string>]
  readonly gloss: string
  readonly definition: string
  readonly frames: readonly [WordFrame, ...ReadonlyArray<LaterFrame>]
}

export type Lesson = {
  readonly id: LessonId
  readonly words: ReadonlyArray<LessonWord>
}
