import type { ReactElement } from 'react'
import { strokeWidths } from '../../design/tokens'

export function SealIcon(): ReactElement {
  return (
    <svg
      viewBox="0 0 24 24"
      aria-hidden="true"
      focusable="false"
      data-icon="seal"
      className="size-icon shrink-0"
    >
      <circle cx={12} cy={12} r={12} className="fill-on-block" />
      <path
        d="M7 12.5 10.5 16 17 8.5"
        fill="none"
        strokeWidth={strokeWidths.icon}
        strokeLinecap="round"
        strokeLinejoin="round"
        className="stroke-block-peach"
      />
    </svg>
  )
}
