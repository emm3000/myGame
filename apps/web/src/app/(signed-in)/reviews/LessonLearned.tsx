import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { LabelText } from '@/design-system/LabelText'
import type { Lesson } from '@/learner/Lesson'
import { lessonNumberOf } from '@/learner/lessonNumberOf'
import type { RatedVerdict } from './useAnswer'

type RightVerdict = Extract<RatedVerdict, { readonly kind: 'correct' }>

export interface LessonLearnedProps {
  readonly learned: NonNullable<RightVerdict['retainedLesson']>
  readonly lessons: ReadonlyArray<Lesson>
}

export function LessonLearned({ learned, lessons }: LessonLearnedProps): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const isListed = lessons.some(({ id }) => id === learned.lessonId)
  const label = fixedCopy((catalog) =>
    isListed
      ? catalog.reviewLessonRetained({ number: lessonNumberOf(learned.lessonId, lessons) })
      : catalog.reviewThisLessonRetained(),
  )
  return (
    <p className="m-0 font-sans text-body text-ink">
      <LabelText label={label} /> <span lang="en">{learned.words.join(', ')}</span>
    </p>
  )
}
