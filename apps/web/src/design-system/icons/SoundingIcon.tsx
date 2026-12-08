import type { ReactElement } from 'react'

const bars = [
  { left: 5, top: 8, height: 8, motionClass: 'motion-safe:animate-sounding-bar-1' },
  { left: 11, top: 4, height: 16, motionClass: 'motion-safe:animate-sounding-bar-2' },
  { left: 17, top: 8, height: 8, motionClass: 'motion-safe:animate-sounding-bar-3' },
]

export function SoundingIcon(): ReactElement {
  return (
    <svg
      data-icon="sounding"
      viewBox="0 0 24 24"
      fill="currentColor"
      aria-hidden="true"
      focusable="false"
      className="size-icon shrink-0"
    >
      {bars.map(({ left, top, height, motionClass }) => (
        <rect
          key={left}
          x={left}
          y={top}
          width={2}
          height={height}
          rx={1}
          className={motionClass}
        />
      ))}
    </svg>
  )
}
