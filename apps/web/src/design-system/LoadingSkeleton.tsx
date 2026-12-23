import { type ReactElement, useEffect, useState } from 'react'
import type { Label } from './Label'
import { LabelText } from './LabelText'
import { numberBefore } from './numberBefore'
import { durations } from './tokens'
import { WorkingDots } from './WorkingDots'

export type SkeletonBlock = 'control' | 'secondary' | 'action' | 'thumbnail' | 'place-card'

export interface LoadingSkeletonProps {
  readonly line: Label
  readonly groups: ReadonlyArray<ReadonlyArray<SkeletonBlock>>
}

const revealMs = numberBefore('ms', durations.reveal)

const blockHeightClasses: Readonly<Record<SkeletonBlock, string>> = {
  control: 'min-h-control',
  secondary: 'min-h-secondary',
  action: 'min-h-action',
  thumbnail: 'size-thumbnail',
  'place-card': 'size-place-card',
}

function useIsRevealed(): boolean {
  const [isRevealed, setIsRevealed] = useState(false)

  useEffect(() => {
    const reveal = setTimeout(() => setIsRevealed(true), revealMs)
    return () => clearTimeout(reveal)
  }, [])

  return isRevealed
}

function SkeletonBlocks({
  groups,
}: {
  readonly groups: LoadingSkeletonProps['groups']
}): ReactElement {
  const columnsClass = groups.length > 1 ? 'lg:grid-cols-2' : ''
  return (
    <div aria-hidden="true" className={`grid items-start gap-6 ${columnsClass}`}>
      {groups.map((blocks, groupIndex) => (
        // biome-ignore lint/suspicious/noArrayIndexKey: a fixed shape that never reorders
        <div key={groupIndex} className="flex min-w-0 flex-col gap-6">
          {blocks.map((block, blockIndex) => (
            <div
              // biome-ignore lint/suspicious/noArrayIndexKey: a fixed shape that never reorders
              key={blockIndex}
              data-skeleton-block=""
              className={`w-full rounded-lg bg-surface-sunken motion-safe:animate-skeleton-pulse ${blockHeightClasses[block]}`}
            />
          ))}
        </div>
      ))}
    </div>
  )
}

function LoadingLine({
  line,
  isDrawn,
}: {
  readonly line: Label
  readonly isDrawn: boolean
}): ReactElement {
  return (
    <div className="flex items-start gap-2 text-ink-muted">
      <WorkingDots />
      <p role="status" className={isDrawn ? 'm-0 min-w-0 font-sans text-caption' : 'sr-only'}>
        <LabelText label={line} />
      </p>
    </div>
  )
}

export function LoadingSkeleton({ line, groups }: LoadingSkeletonProps): ReactElement {
  const isRevealed = useIsRevealed()
  return (
    <section aria-busy="true" className="flex flex-col gap-6">
      <LoadingLine line={line} isDrawn={isRevealed} />
      {isRevealed && <SkeletonBlocks groups={groups} />}
    </section>
  )
}
