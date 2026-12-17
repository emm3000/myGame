import type { OpenText } from '@mygame/contracts'
import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { ButtonLink } from '../design-system/ButtonLink'
import { LabelText } from '../design-system/LabelText'
import { VoicedSentences } from '../voice/VoicedSentences'

export interface LessonsTextScreenProps {
  readonly text: OpenText
}

export function LessonsTextScreen({ text }: LessonsTextScreenProps): ReactElement {
  const titleId = useId()
  const { chrome } = usePlayerCopy()
  return (
    <div className="mx-auto flex w-full max-w-form flex-col gap-4">
      <h1 id={titleId} lang="en" className="m-0 font-sans text-title text-ink">
        {text.title}
      </h1>
      <VoicedSentences sentences={text.sentences} labelledBy={titleId} />
      <ButtonLink tone="door" to="/learn">
        <LabelText label={chrome((catalog) => catalog.lessonsGoToLessons())} />
      </ButtonLink>
    </div>
  )
}
