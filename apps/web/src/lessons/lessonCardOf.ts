import type { LearnerOverview } from '@mygame/contracts'
import type { WordStanding } from '@mygame/domain'
import type { PlayerCopy } from '../copy/PlayerCopy'
import type { Label } from '../design-system/Label'
import { lessonNumberOf } from '../learner/lessonNumberOf'

type Lesson = LearnerOverview['lessons'][number]

export interface LessonCardContent {
  readonly lessonId: string
  readonly title: Label
  readonly theme: string
  readonly wordsLine: Label
  readonly studyLabel: Label
  readonly standings: ReadonlyArray<WordStanding>
  readonly isStudied: boolean
}

export function lessonCardOf(
  lesson: Lesson,
  overview: LearnerOverview,
  { chrome }: PlayerCopy,
): LessonCardContent {
  const number = lessonNumberOf(lesson.id, overview)
  return {
    lessonId: lesson.id,
    title: chrome((catalog) => catalog.lessonsLessonTitle({ number })),
    theme: lesson.theme,
    wordsLine: chrome((catalog) => catalog.lessonsLessonWords({ count: lesson.words.length })),
    studyLabel: chrome((catalog) => catalog.lessonsLessonStudy({ number })),
    standings: lesson.words.map(({ standing }) => standing),
    isStudied: lesson.isStudied,
  }
}
