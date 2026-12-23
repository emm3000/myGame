import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { LabelText } from '@/design-system/LabelText'
import type { Lesson } from '@/learner/Lesson'
import { LessonPath } from '@/learner/LessonPath'
import { lessonNumberOf } from '@/learner/lessonNumberOf'

const isUnderWay = ({ isRetained, words }: Lesson): boolean =>
  !isRetained && words.some(({ standing }) => standing !== 'notStarted')

export interface LessonUnderWayProps {
  readonly lessons: ReadonlyArray<Lesson>
}

export function LessonUnderWay({ lessons }: LessonUnderWayProps): ReactElement | null {
  const titleId = useId()
  const { chrome } = usePlayerCopy()
  const lesson = lessons.find(isUnderWay)
  if (lesson === undefined) {
    return null
  }
  const number = lessonNumberOf(lesson.id, lessons)
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-2">
      <h2 id={titleId} className="m-0 font-sans text-heading text-ink">
        <LabelText label={chrome((catalog) => catalog.lessonsLessonTitle({ number }))} />
      </h2>
      <LessonPath words={lesson.words} />
    </section>
  )
}
