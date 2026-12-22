import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { Block } from '@/design-system/Block'
import { ButtonLink } from '@/design-system/ButtonLink'
import { blockHueOf } from '@/design-system/blockHueOf'
import { LabelText } from '@/design-system/LabelText'
import type { Lesson } from '@/learner/Lesson'
import { lessonNumberOf } from '@/learner/lessonNumberOf'

export interface LessonReadyProps {
  readonly lessonId: string
  readonly lessons: ReadonlyArray<Lesson>
}

export function LessonReady({ lessonId, lessons }: LessonReadyProps): ReactElement {
  const titleId = useId()
  const { chrome } = usePlayerCopy()
  const number = lessonNumberOf(lessonId, lessons)
  return (
    <div className="flex flex-col gap-3">
      <Block hue={blockHueOf(number - 1)} labelledBy={titleId}>
        <h2 id={titleId} className="m-0 text-display wrap-anywhere">
          <LabelText label={chrome((catalog) => catalog.reviewLessonReady({ number }))} />
        </h2>
      </Block>
      <ButtonLink tone="go" href={`/learn/lessons/${lessonId}`}>
        <LabelText label={chrome((catalog) => catalog.lessonsLessonReadWords())} />
      </ButtonLink>
    </div>
  )
}
