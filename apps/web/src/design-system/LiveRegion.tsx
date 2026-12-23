import { Fragment, type ReactElement } from 'react'
import type { Label } from './Label'
import { LabelText } from './LabelText'

export interface LiveRegionProps {
  readonly labels: ReadonlyArray<Label>
  readonly sequence: number
}

export function LiveRegion({ labels, sequence }: LiveRegionProps): ReactElement {
  return (
    <div aria-live="polite" className="sr-only">
      <span key={sequence}>
        {labels.map((label, index) => (
          <Fragment key={label.text}>
            {index > 0 && ' '}
            <LabelText label={label} />
          </Fragment>
        ))}
      </span>
    </div>
  )
}
