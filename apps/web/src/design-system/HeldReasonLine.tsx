import type { ReactElement } from 'react'
import type { ButtonState, HeldReason } from './ButtonState'
import { LabelText } from './LabelText'

const lineClass = 'flex flex-wrap items-baseline gap-x-3 gap-y-1'

function ReasonWords({ held }: { readonly held: HeldReason }): ReactElement {
  return (
    <>
      <span className="font-sans text-caption text-warning-ink">
        <LabelText label={held.reason} />
      </span>
      {held.ready !== undefined && (
        <>
          {' '}
          <span className="font-sans font-semibold text-caption text-ink tabular-nums">
            <LabelText label={held.ready} />
          </span>
        </>
      )}
    </>
  )
}

const heldReasonOf = (state: ButtonState): HeldReason | undefined =>
  state.kind === 'blocked' || state.kind === 'marked' ? state : undefined

export function HeldReasonLine({
  id,
  state,
  announcesReason,
}: {
  readonly id: string
  readonly state: ButtonState
  readonly announcesReason: boolean
}): ReactElement {
  const held = heldReasonOf(state)
  const isAnnounced = announcesReason && state.kind === 'marked'
  return (
    <>
      {held !== undefined && !isAnnounced && (
        <span id={id} className={lineClass}>
          <ReasonWords held={held} />
        </span>
      )}
      {announcesReason && (
        <span
          id={isAnnounced ? id : undefined}
          aria-live="polite"
          className={`${lineClass} empty:absolute`}
        >
          {held !== undefined && isAnnounced && <ReasonWords held={held} />}
        </span>
      )}
    </>
  )
}
