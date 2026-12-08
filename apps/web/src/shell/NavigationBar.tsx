import { Link } from '@tanstack/react-router'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { formatQuantity } from '../design-system/formatQuantity'
import { LabelText } from '../design-system/LabelText'
import { type Tab, tabFaces, tabsInOrder } from './tabs'

export interface NavigationBarProps {
  readonly openTab: Tab
  readonly dueCount: number
}

const tabsBetweenRoomsClass =
  'grid-cols-[minmax(0,theme(spacing.2))_repeat(4,minmax(min-content,1fr))_minmax(0,theme(spacing.2))]'

const tabFocusClass =
  'group-focus-visible:outline-3 group-focus-visible:outline-offset-2 group-focus-visible:outline-focus'

function DueFigure({ count }: { readonly count: number }): ReactElement {
  return (
    <span
      aria-hidden="true"
      className="absolute top-0 left-4 rounded-pill bg-action px-1 font-sans text-meta text-on-action tabular-nums"
    >
      {formatQuantity(count)}
    </span>
  )
}

function DueLine({ count }: { readonly count: number }): ReactElement {
  const copy = usePlayerCopy()
  return (
    <>
      {' '}
      <span className="sr-only">
        <LabelText
          label={copy.chrome((catalog) =>
            catalog.reportReviewsDue({ count: formatQuantity(count) }),
          )}
        />
      </span>
    </>
  )
}

function NavigationTab({
  tab,
  isOpen,
  dueCount,
}: {
  readonly tab: Tab
  readonly isOpen: boolean
  readonly dueCount: number
}): ReactElement {
  const copy = usePlayerCopy()
  const { root, nameOf, Icon } = tabFaces[tab]
  return (
    <Link
      to={root}
      activeOptions={{ exact: true }}
      aria-current={isOpen ? 'page' : undefined}
      className={`group grid grid-cols-subgrid py-2 font-sans no-underline outline-none first:col-span-2 last:col-span-2 ${isOpen ? 'text-ink' : 'text-ink-muted'}`}
    >
      <span
        className={`relative flex min-h-secondary min-w-12 flex-col items-center gap-1 py-1 group-first:col-start-2 ${tabFocusClass}`}
      >
        {isOpen && <span aria-hidden="true" className="absolute inset-x-0 -top-2 h-track bg-ink" />}
        <span className="relative flex">
          <Icon sizeClass="size-icon" />
          {dueCount > 0 && <DueFigure count={dueCount} />}
        </span>
        <span className={`px-1 text-center ${isOpen ? 'text-label' : 'text-caption'}`}>
          <LabelText label={copy.chrome(nameOf)} />
        </span>
        {dueCount > 0 && <DueLine count={dueCount} />}
      </span>
    </Link>
  )
}

export function NavigationBar({ openTab, dueCount }: NavigationBarProps): ReactElement {
  const copy = usePlayerCopy()
  const name = copy.chrome((catalog) => catalog.shellTitle())
  return (
    <nav aria-label={name.text} className="border-line border-t bg-surface-raised">
      <div className={`mx-auto grid max-w-form ${tabsBetweenRoomsClass}`}>
        {tabsInOrder.map((tab) => (
          <NavigationTab
            key={tab}
            tab={tab}
            isOpen={tab === openTab}
            dueCount={tab === 'learn' ? dueCount : 0}
          />
        ))}
      </div>
    </nav>
  )
}
