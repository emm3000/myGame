import { Link } from '@tanstack/react-router'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { focusTargetClass } from '../design-system/focusTargetClass'
import { formatQuantity } from '../design-system/formatQuantity'
import { LabelText } from '../design-system/LabelText'
import { type Tab, tabFaces, tabsInOrder } from './tabs'

export interface NavigationBarProps {
  readonly openTab: Tab
  readonly dueCount: number
}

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
    <div className="relative flex flex-1">
      {isOpen && <span aria-hidden="true" className="absolute inset-x-0 -top-2 h-track bg-ink" />}
      <Link
        to={root}
        activeOptions={{ exact: true }}
        aria-current={isOpen ? 'page' : undefined}
        className={`flex min-h-secondary w-full min-w-12 flex-col items-center gap-1 py-1 font-sans no-underline ${focusTargetClass} ${isOpen ? 'text-ink' : 'text-ink-muted'}`}
      >
        <span className="relative flex">
          <Icon sizeClass="size-icon" />
          {dueCount > 0 && <DueFigure count={dueCount} />}
        </span>
        <span className={`px-1 text-center ${isOpen ? 'text-label' : 'text-caption'}`}>
          <LabelText label={copy.chrome(nameOf)} />
        </span>
        {dueCount > 0 && <DueLine count={dueCount} />}
      </Link>
    </div>
  )
}

export function NavigationBar({ openTab, dueCount }: NavigationBarProps): ReactElement {
  const copy = usePlayerCopy()
  const name = copy.chrome((catalog) => catalog.shellTitle())
  return (
    <nav aria-label={name.text} className="border-line border-t bg-surface-raised">
      <div className="mx-auto flex max-w-form py-2 before:basis-2 after:basis-2">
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
