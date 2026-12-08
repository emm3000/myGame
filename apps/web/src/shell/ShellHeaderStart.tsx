import type { TownOverview } from '@mygame/contracts'
import { Link } from '@tanstack/react-router'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { focusTargetClass } from '../design-system/focusTargetClass'
import { BackIcon } from '../design-system/icons/BackIcon'
import { LabelText } from '../design-system/LabelText'
import { TextLink } from '../design-system/TextLink'
import type { ShellFrame } from './shellFrameOf'
import { type Tab, tabFaces } from './tabs'

export interface ShellHeaderStartProps {
  readonly frame: ShellFrame
  readonly town: TownOverview | undefined
}

function TownHeader({ town }: { readonly town: TownOverview }): ReactElement {
  const copy = usePlayerCopy()
  const label = copy.chrome((catalog) =>
    town.label === 'city' ? catalog.townLabelCity() : catalog.townLabelTown(),
  )
  return (
    <div className="flex min-w-0 flex-col items-start">
      <h1 className="m-0 font-sans text-headline text-ink wrap-anywhere">
        {town.name} <span aria-hidden="true">·</span> <LabelText label={label} />
      </h1>
      <TextLink to="/town/news">
        <LabelText label={copy.chrome((catalog) => catalog.newsTitle())} />
      </TextLink>
    </div>
  )
}

function TabTitle({ tab }: { readonly tab: Tab }): ReactElement {
  const copy = usePlayerCopy()
  return (
    <h1 className="m-0 font-sans text-headline text-ink">
      <LabelText label={copy.chrome(tabFaces[tab].nameOf)} />
    </h1>
  )
}

function TabRootTitle({
  tab,
  town,
}: {
  readonly tab: Tab
  readonly town: TownOverview | undefined
}): ReactElement | null {
  if (tab === 'today' || tab === 'learn') {
    return <TabTitle tab={tab} />
  }
  return tab === 'town' && town !== undefined ? <TownHeader town={town} /> : null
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

export function ShellHeaderStart({ frame, town }: ShellHeaderStartProps): ReactElement | null {
  switch (frame.kind) {
    case 'loadingToday':
    case 'naming':
      return null
    case 'tabRoot':
      return <TabRootTitle tab={frame.tab} town={town} />
    case 'place':
      return <BackLink tab={frame.tab} />
    case 'task':
      return <BackLink tab="today" />
  }
}
