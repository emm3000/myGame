import { Link } from '@tanstack/react-router'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { focusTargetClass } from '../design-system/focusTargetClass'
import { BackIcon } from '../design-system/icons/BackIcon'
import { LabelText } from '../design-system/LabelText'
import type { ShellFrame } from './shellFrameOf'
import { type Tab, tabFaces } from './tabs'

export interface ShellHeaderStartProps {
  readonly frame: ShellFrame
}

function TabTitle({ tab }: { readonly tab: Tab }): ReactElement {
  const copy = usePlayerCopy()
  return (
    <h1 className="m-0 font-sans text-headline text-ink">
      <LabelText label={copy.chrome(tabFaces[tab].nameOf)} />
    </h1>
  )
}

function BackLink({ tab }: { readonly tab: Tab }): ReactElement {
  const copy = usePlayerCopy()
  const { root, nameOf } = tabFaces[tab]
  return (
    <Link
      to={root}
      className={`inline-flex min-h-control items-center gap-1 font-sans text-meta text-ink-muted no-underline ${focusTargetClass}`}
    >
      <BackIcon />
      <LabelText label={copy.chrome(nameOf)} />
    </Link>
  )
}

export function ShellHeaderStart({ frame }: ShellHeaderStartProps): ReactElement | null {
  switch (frame.kind) {
    case 'tabRoot':
      return frame.tab === 'me' ? null : <TabTitle tab={frame.tab} />
    case 'place':
      return <BackLink tab={frame.tab} />
    case 'task':
      return <BackLink tab="today" />
  }
}
