import type { KeepGoingWord, NextStep, NextStepText } from '@mygame/contracts'
import type { ReactElement } from 'react'
import type { ApiRefusal } from '../api/apiClient'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { ButtonLink } from '../design-system/ButtonLink'
import { Panel } from '../design-system/Panel'
import { ReadFailed } from '../design-system/ReadFailed'
import { ReadingSentences } from '../design-system/ReadingSentences'
import { refusalLineOf } from '../refusals/refusalLineOf'
import { frameTextOf } from '../review/frameTextOf'
import { TodaySection } from './TodaySection'
import type { KeepGoingFramesHandle } from './useKeepGoingFrames'

export interface KeepGoingProps {
  readonly nextStep: NextStep
  readonly frames: KeepGoingFramesHandle
}

function NewestTextDoor({ text }: { readonly text: NextStepText }): ReactElement {
  return (
    <ButtonLink tone="door" to="/learn/texts/$textId" params={{ textId: text.id }}>
      <span lang="en">{text.title}</span>
    </ButtonLink>
  )
}

function WordFrames({ words }: { readonly words: ReadonlyArray<KeepGoingWord> }): ReactElement {
  const sentences = words.flatMap(({ frames }) => frames)
  const shownText = sentences.map((frame) => frameTextOf(frame)).join(' ')
  return (
    <Panel
      element="section"
      toneClass="bg-surface-sunken font-sans text-ink"
      spacingClass="gap-3 p-4"
    >
      <ReadingSentences key={shownText} sentences={sentences} ground="sunken" />
    </Panel>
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
      retryLabel={copy.chrome((catalog) => catalog.townTryAgain())}
      retryTone="outlined"
      onRetry={onRetry}
    />
  )
}

const offerOf = ({ nextStep, frames: { state, reread } }: KeepGoingProps): ReactElement | null => {
  if (nextStep.kind !== 'caughtUp') {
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
      return state.words.length === 0 ? null : <WordFrames words={state.words} />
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
