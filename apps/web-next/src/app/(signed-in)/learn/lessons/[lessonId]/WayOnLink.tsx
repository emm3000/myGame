import type { LearnerNextStep } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ButtonLink } from '@/design-system/ButtonLink'
import { LabelText } from '@/design-system/LabelText'
import { useLessonWalk } from '../LessonWalkProvider'

export interface WayOnLinkProps {
  readonly lessonId: string
  readonly nextStep: LearnerNextStep
  readonly tone: 'go' | 'door'
}

export function WayOnLink({ lessonId, nextStep, tone }: WayOnLinkProps): ReactElement {
  const { chrome } = usePlayerCopy()
  const { openedLessonIds } = useLessonWalk()
  const unreadLessonIds = nextStep.kind === 'reviews' ? nextStep.readFirst : []
  const nextLessonId = unreadLessonIds.find(
    (unreadId) => unreadId !== lessonId && !openedLessonIds.includes(unreadId),
  )
  if (nextLessonId === undefined) {
    return (
      <ButtonLink tone={tone} href="/reviews">
        <LabelText label={chrome((catalog) => catalog.reviewStart())} />
      </ButtonLink>
    )
  }
  return (
    <ButtonLink tone={tone} href={`/learn/lessons/${nextLessonId}`}>
      <LabelText label={chrome((catalog) => catalog.lessonsLessonNext())} />
    </ButtonLink>
  )
}
