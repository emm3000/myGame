import type { LearnerNextStep } from '@mygame/contracts'
import type { ReactElement } from 'react'
import type { ApiRefusal } from '../api/apiClient'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { ButtonLink } from '../design-system/ButtonLink'
import { ReadFailed } from '../design-system/ReadFailed'
import { refusalLineOf } from '../refusals/refusalLineOf'
import { VoicedSentences } from '../voice/VoicedSentences'
import { TodaySection } from './TodaySection'
import type { KeepGoingFramesHandle } from './useKeepGoingFrames'

type NewestText = NonNullable<Exclude<LearnerNextStep, { readonly kind: 'reviews' }>['text']>

export interface KeepGoingProps {
  readonly nextStep: LearnerNextStep
  readonly frames: KeepGoingFramesHandle
}

function NewestTextDoor({ text }: { readonly text: NewestText }): ReactElement {
  return (
    <ButtonLink tone="door" to="/learn/texts/$textId" params={{ textId: text.id }}>
      <span lang="en">{text.title}</span>
    </ButtonLink>
  )
}

function FramesFailed({
  refusal,
  onRetry,
}: {
  readonly refusal: ApiRefusal
  readonly onRetry: () => void
}): ReactElement {
  const copy = usePlayerCopy()
  return (
    <ReadFailed
      message={copy.fixedCopy((catalog) => refusalLineOf(catalog, refusal))}
      retryLabel={copy.chrome((catalog) => catalog.lessonsTryAgain())}
      retryTone="outlined"
      onRetry={onRetry}
    />
  )
}

const offerOf = ({ nextStep, frames: { state, reread } }: KeepGoingProps): ReactElement | null => {
  if (nextStep.kind === 'reviews') {
    return null
  }
  if (nextStep.text !== null) {
    return <NewestTextDoor text={nextStep.text} />
  }
  switch (state.kind) {
    case 'loading':
      return null
    case 'refused':
      return <FramesFailed refusal={state.refusal} onRetry={reread} />
    case 'read':
      return state.words.length === 0 ? null : (
        <VoicedSentences sentences={state.words.flatMap(({ frames }) => frames)} />
      )
  }
}

export function KeepGoing(props: KeepGoingProps): ReactElement | null {
  const copy = usePlayerCopy()
  const offer = offerOf(props)
  return (
    offer && (
      <TodaySection title={copy.chrome((catalog) => catalog.todayKeepGoing())}>
        {offer}
      </TodaySection>
    )
  )
}
