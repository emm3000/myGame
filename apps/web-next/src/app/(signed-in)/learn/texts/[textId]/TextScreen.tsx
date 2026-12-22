'use client'
import type { OpenText } from '@mygame/contracts'
import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ButtonLink } from '@/design-system/ButtonLink'
import { LabelText } from '@/design-system/LabelText'
import { VoicedSentences } from '@/voice/VoicedSentences'

export function TextScreen({ text }: { readonly text: OpenText }): ReactElement {
  const titleId = useId()
  const { chrome } = usePlayerCopy()
  return (
    <div className="flex flex-col gap-4">
      <h1 id={titleId} lang="en" className="m-0 font-sans text-title text-ink">
        {text.title}
      </h1>
      <VoicedSentences sentences={text.sentences} labelledBy={titleId} />
      <ButtonLink tone="door" href="/learn">
        <LabelText label={chrome((catalog) => catalog.lessonsGoToLessons())} />
      </ButtonLink>
    </div>
  )
}
