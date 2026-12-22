import type { LearnerOverview, WordSupport } from '@mygame/contracts'
import type { Lesson } from '@/learner/Lesson'
import { lessonNumberOf } from '@/learner/lessonNumberOf'
import { frameTextOf } from '@/voice/frameTextOf'

export interface LessonWord {
  readonly word: string
  readonly frame: string
  readonly support: WordSupport | null
}

export interface LessonWords {
  readonly lessonId: string
  readonly number: number
  readonly theme: string
  readonly words: readonly [LessonWord, ...ReadonlyArray<LessonWord>]
}

const readableWordsOf = (lesson: Lesson): ReadonlyArray<LessonWord> =>
  lesson.words.flatMap(({ reading, support }) =>
    reading === null ? [] : [{ word: reading.word, frame: frameTextOf(reading.frame), support }],
  )

export function lessonWordsOf(
  { lessons }: LearnerOverview,
  lessonId: string,
): LessonWords | undefined {
  const lesson = lessons.find(({ id }) => id === lessonId)
  if (lesson === undefined) {
    return undefined
  }
  const [first, ...rest] = readableWordsOf(lesson)
  if (first === undefined) {
    return undefined
  }
  return {
    lessonId,
    number: lessonNumberOf(lessonId, lessons),
    theme: lesson.theme,
    words: [first, ...rest],
  }
}
