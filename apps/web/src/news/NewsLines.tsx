import type { ReactElement } from 'react'
import { LabelText } from '../design-system/LabelText'
import type { NewsRow } from './newsRowOf'

export interface NewsLinesProps {
  readonly row: NewsRow
  readonly ground: 'paper' | 'block'
  readonly lineId?: string
}

const inkOf: Readonly<Record<NewsLinesProps['ground'], { line: string; muted: string }>> = {
  paper: { line: 'text-ink', muted: 'text-ink-muted' },
  block: { line: 'text-on-block', muted: 'text-on-block-muted' },
}

export function NewsLines({ row, ground, lineId }: NewsLinesProps): ReactElement {
  const ink = inkOf[ground]
  return (
    <>
      <time
        dateTime={row.occurredAt}
        className={`whitespace-nowrap font-sans text-caption ${ink.muted}`}
      >
        <LabelText label={row.instant} />
      </time>
      <p id={lineId} className={`m-0 font-sans text-body ${ink.line}`}>
        <LabelText label={row.line} />
      </p>
      {row.amounts !== undefined && (
        <p className={`m-0 font-sans text-caption ${ink.muted}`}>
          <LabelText label={row.amounts} />
        </p>
      )}
    </>
  )
}
