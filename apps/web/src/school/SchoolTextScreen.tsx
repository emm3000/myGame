import type { OpenText } from '@mygame/contracts'
import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Block } from '../design-system/Block'
import { ButtonLink } from '../design-system/ButtonLink'
import { LabelText } from '../design-system/LabelText'
import { ReadingSentences } from '../design-system/ReadingSentences'

export interface SchoolTextScreenProps {
  readonly text: OpenText
}

export function SchoolTextScreen({ text }: SchoolTextScreenProps): ReactElement {
  const titleId = useId()
  const { chrome } = usePlayerCopy()
  return (
    <div className="mx-auto flex w-full max-w-form flex-col gap-4">
      <h1 id={titleId} lang="en" className="m-0 font-sans text-title text-ink">
        {text.title}
      </h1>
      <Block hue="peach" labelledBy={titleId}>
        <ReadingSentences sentences={text.sentences} ground="block" />
      </Block>
      <ButtonLink tone="door" to="/learn">
        <LabelText label={chrome((catalog) => catalog.schoolGoToLessons())} />
      </ButtonLink>
    </div>
  )
}
