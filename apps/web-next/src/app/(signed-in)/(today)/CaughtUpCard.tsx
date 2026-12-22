import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { Block } from '@/design-system/Block'
import { SealIcon } from '@/design-system/icons/SealIcon'
import type { Label } from '@/design-system/Label'
import { LabelText } from '@/design-system/LabelText'
import { NextReviewLine } from './NextReviewLine'

export interface CaughtUpCardProps {
  readonly title: Label
  readonly readAt: string
  readonly nextDueAt: string | null
}

export function CaughtUpCard({ title, readAt, nextDueAt }: CaughtUpCardProps): ReactElement {
  const titleId = useId()
  const { chrome } = usePlayerCopy()
  return (
    <Block hue="peach" labelledBy={titleId}>
      <div className="flex gap-3">
        <SealIcon />
        <div className="flex min-w-0 flex-col gap-1">
          <h2 id={titleId} className="m-0 text-meta text-on-block-muted">
            <LabelText label={title} />
          </h2>
          <p className="m-0 text-title wrap-anywhere">
            <LabelText label={chrome((catalog) => catalog.reviewNoneDue())} />
          </p>
          {nextDueAt !== null && <NextReviewLine readAt={readAt} nextDueAt={nextDueAt} />}
        </div>
      </div>
    </Block>
  )
}
