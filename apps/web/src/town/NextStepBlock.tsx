import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Block } from '../design-system/Block'
import { CountdownLine } from '../design-system/CountdownLine'
import { LabelText } from '../design-system/LabelText'
import type { NextStepCardContent } from './nextStepCardOf'

export interface NextStepBlockProps {
  readonly content: NextStepCardContent
}

export function NextStepBlock({
  content: { line, detail, countdown },
}: NextStepBlockProps): ReactElement {
  const titleId = useId()
  const copy = usePlayerCopy()
  return (
    <Block hue="peach" labelledBy={titleId}>
      <h2 id={titleId} className="m-0 text-meta text-on-block-muted">
        <LabelText label={copy.chrome((catalog) => catalog.townNextTitle())} />
      </h2>
      <p className="m-0 text-display wrap-anywhere">
        <LabelText label={line} />
      </p>
      {detail !== undefined && (
        <p className="m-0 text-body">
          <LabelText label={detail} />
        </p>
      )}
      {countdown !== undefined && <CountdownLine {...countdown} ground="block" />}
    </Block>
  )
}
