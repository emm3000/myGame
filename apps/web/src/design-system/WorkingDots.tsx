import type { ReactElement } from 'react'

const dots = [
  { centerX: 5, motionClass: 'motion-safe:animate-working-dot-1' },
  { centerX: 12, motionClass: 'motion-safe:animate-working-dot-2' },
  { centerX: 19, motionClass: 'motion-safe:animate-working-dot-3' },
]

export function WorkingDots(): ReactElement {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="currentColor"
      aria-hidden="true"
      focusable="false"
      className="size-icon shrink-0"
    >
      {dots.map(({ centerX, motionClass }) => (
        <circle
          key={centerX}
          data-working-dot=""
          cx={centerX}
          cy={12}
          r={2.5}
          className={`origin-center transform-fill ${motionClass}`}
        />
      ))}
    </svg>
  )
}
