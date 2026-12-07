import type { TipKind } from '@mygame/contracts'
import { type ReactElement, useId } from 'react'
import type { ChromeCatalog } from '../copy/PlayerCopy'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import { LabelText } from '../design-system/LabelText'

export interface TipNoteProps {
  readonly tip: TipKind | null
  readonly onClose: (tip: TipKind) => void
}

const lineOfTip: Readonly<Record<TipKind, (catalog: ChromeCatalog) => string>> = {
  people: (catalog) => catalog.townTipPeople(),
  seasons: (catalog) => catalog.townTipSeasons(),
  waitingList: (catalog) => catalog.townTipWaitingList(),
  office: (catalog) => catalog.townTipOffice(),
  jobs: (catalog) => catalog.townTipJobs(),
  fullStore: (catalog) => catalog.townTipFullStore(),
}

export function TipNote({ tip, onClose }: TipNoteProps): ReactElement | null {
  const titleId = useId()
  const copy = usePlayerCopy()
  if (tip === null) {
    return null
  }
  return (
    <section
      aria-labelledby={titleId}
      className="flex flex-col gap-1 rounded-md bg-surface-raised px-5 pt-4 pb-1"
    >
      <h2 id={titleId} className="m-0 font-sans text-meta text-ink-muted">
        <LabelText label={copy.chrome((catalog) => catalog.townTipTitle())} />
      </h2>
      <p className="m-0 font-sans text-body text-ink">
        <LabelText label={copy.chrome(lineOfTip[tip])} />
      </p>
      <div>
        <Button type="button" tone="link" onClick={() => onClose(tip)}>
          <LabelText label={copy.chrome((catalog) => catalog.townTipClose())} />
        </Button>
      </div>
    </section>
  )
}
