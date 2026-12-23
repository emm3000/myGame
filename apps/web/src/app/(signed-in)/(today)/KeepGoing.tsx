import type { KeepGoingFrames, LearnerNextStep } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ButtonLink } from '@/design-system/ButtonLink'
import { VoicedSentences } from '@/voice/VoicedSentences'
import { FramesFailed } from './FramesFailed'
import { TodaySection } from './TodaySection'

export interface KeepGoingProps {
  readonly nextStep: LearnerNextStep
  readonly frames: KeepGoingFrames | 'failed'
}

export function KeepGoing({ nextStep, frames }: KeepGoingProps): ReactElement | null {
  const { chrome } = usePlayerCopy()
  const title = chrome((catalog) => catalog.todayKeepGoing())

  if (nextStep.kind === 'reviews') {
    return null
  }
  if (nextStep.text !== null) {
    return (
      <TodaySection title={title}>
        <ButtonLink tone="door" href={`/learn/texts/${nextStep.text.id}`}>
          <span lang="en">{nextStep.text.title}</span>
        </ButtonLink>
      </TodaySection>
    )
  }
  if (frames === 'failed') {
    return (
      <TodaySection title={title}>
        <FramesFailed />
      </TodaySection>
    )
  }
  if (frames.words.length === 0) {
    return null
  }
  return (
    <TodaySection title={title}>
      <VoicedSentences sentences={frames.words.flatMap((word) => word.frames)} />
    </TodaySection>
  )
}
