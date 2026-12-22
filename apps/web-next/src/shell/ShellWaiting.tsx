'use client'
import { usePathname } from 'next/navigation'
import type { ReactElement } from 'react'
import { WorkingDots } from '@/design-system/WorkingDots'
import { tabsBetweenRoomsClass } from './NavigationBar'
import { shellFrameOf } from './shellFrameOf'
import { type Tab, tabFaces, tabsInOrder } from './tabs'

const nameNotKnownYet = '\u00a0'

function WaitingTab({
  tab,
  isOpen,
}: {
  readonly tab: Tab
  readonly isOpen: boolean
}): ReactElement {
  const { Icon } = tabFaces[tab]
  return (
    <div
      data-waiting-tab=""
      className={`group grid grid-cols-subgrid py-2 font-sans first:col-span-2 last:col-span-2 ${isOpen ? 'text-ink' : 'text-ink-muted'}`}
    >
      <span className="flex min-h-secondary min-w-12 flex-col items-center gap-1 py-1 group-first:col-start-2">
        <Icon sizeClass="size-icon" />
        <span className="text-caption">{nameNotKnownYet}</span>
      </span>
    </div>
  )
}

export function ShellWaiting(): ReactElement {
  const frame = shellFrameOf(usePathname())
  return (
    <div aria-busy="true" className="flex min-h-screen flex-col bg-surface text-ink-muted">
      <div className="py-2">
        <div className="min-h-control" />
      </div>
      <div className="grow px-5 pt-2 pb-6 md:px-8">
        <div className="mx-auto w-full max-w-form">
          <WorkingDots />
        </div>
      </div>
      {frame.kind !== 'task' && (
        <div className="sticky bottom-0 border-line border-t bg-surface-raised">
          <div className={`mx-auto grid max-w-form ${tabsBetweenRoomsClass}`}>
            {tabsInOrder.map((tab) => (
              <WaitingTab key={tab} tab={tab} isOpen={tab === frame.tab} />
            ))}
          </div>
        </div>
      )}
    </div>
  )
}
