import type { ReactElement } from 'react'
import { ClockIcon } from './icons/ClockIcon'
import type { Label } from './Label'
import { LabelText } from './LabelText'

export interface SlotCountdown {
  readonly words: Label
  readonly time: Label
}

export type CountdownGround = 'paper' | 'block'

const groundClass: Readonly<
  Record<CountdownGround, { readonly line: string; readonly time: string }>
> = {
  paper: { line: 'text-ink-muted', time: 'text-ink' },
  block: { line: 'text-on-block-muted', time: 'text-on-block' },
}

export function CountdownLine({
  words,
  time,
  ground = 'paper',
}: SlotCountdown & { readonly ground?: CountdownGround }): ReactElement {
  const { line, time: timeClass } = groundClass[ground]
  return (
    <span role="timer" data-ground={ground} className={`flex items-center gap-2 font-sans ${line}`}>
      <ClockIcon sizeClass="size-icon shrink-0" />
      <span className="flex min-w-0 flex-wrap items-center gap-x-2 gap-y-1">
        <span className="text-caption">
          <LabelText label={words} />
        </span>
        <span className={`text-heading tabular-nums ${timeClass}`}>
          <LabelText label={time} />
        </span>
      </span>
    </span>
  )
}
