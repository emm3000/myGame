import type { ReactElement } from 'react'

export function RecordingIcon(): ReactElement {
  return (
    <svg
      data-icon="recording"
      viewBox="0 0 24 24"
      fill="currentColor"
      aria-hidden="true"
      focusable="false"
      className="size-icon shrink-0"
    >
      <circle cx={12} cy={12} r={5} className="motion-safe:animate-recording-circle" />
    </svg>
  )
}
