import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ButtonLink } from '@/design-system/ButtonLink'
import { LabelText } from '@/design-system/LabelText'
import type { Lesson } from '@/learner/Lesson'
import { lessonNumberOf } from '@/learner/lessonNumberOf'

export interface ReviewsLinkProps {
  readonly unreadLessonId: string | undefined
  readonly lessons: ReadonlyArray<Lesson>
}

export function ReviewsLink({ unreadLessonId, lessons }: ReviewsLinkProps): ReactElement {
  const { chrome } = usePlayerCopy()
  if (unreadLessonId === undefined) {
    return (
      <ButtonLink tone="goOutlined" href="/reviews">
        <LabelText label={chrome((catalog) => catalog.reviewStart())} />
      </ButtonLink>
    )
  }
  const number = lessonNumberOf(unreadLessonId, lessons)
  return (
    <ButtonLink tone="goOutlined" href={`/learn/lessons/${unreadLessonId}`}>
      <LabelText
        label={chrome(
          (catalog) =>
            `${catalog.lessonsLessonTitle({ number })} · ${catalog.lessonsLessonReadWords()}`,
        )}
      />
    </ButtonLink>
  )
}
