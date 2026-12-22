import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ButtonLink } from '@/design-system/ButtonLink'
import { formatQuantity } from '@/design-system/formatQuantity'
import type { Label } from '@/design-system/Label'
import { LabelText } from '@/design-system/LabelText'
import { StepCard } from './StepCard'

export interface ReviewsCardProps {
  readonly title: Label
  readonly dueCount: number
  readonly unreadLessonId: string | undefined
}

export function ReviewsCard({ title, dueCount, unreadLessonId }: ReviewsCardProps): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <StepCard
      title={title}
      line={chrome((catalog) => catalog.reviewDue({ count: formatQuantity(dueCount) }))}
    >
      {unreadLessonId === undefined ? (
        <ButtonLink tone="go" href="/reviews">
          <LabelText label={chrome((catalog) => catalog.reviewStart())} />
        </ButtonLink>
      ) : (
        <ButtonLink tone="go" href={`/learn/lessons/${unreadLessonId}`}>
          <LabelText label={chrome((catalog) => catalog.lessonsLessonReadWords())} />
        </ButtonLink>
      )}
    </StepCard>
  )
}
