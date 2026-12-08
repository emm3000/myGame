import type { BuildingKind } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { ButtonLink } from '../design-system/ButtonLink'
import { LabelText } from '../design-system/LabelText'
import { HiringSection } from './HiringSection'
import type { LiveTown } from './liveTown'
import type { TownHiring } from './useTownHiring'

export function PlaceOwnParts({
  place,
  town,
  hiring,
}: {
  readonly place: BuildingKind
  readonly town: LiveTown
  readonly hiring: TownHiring
}): ReactElement | null {
  const copy = usePlayerCopy()
  switch (place) {
    case 'school':
      return (
        <ButtonLink tone="door" to="/learn">
          <LabelText label={copy.chrome((catalog) => catalog.schoolGoToLessons())} />
        </ButtonLink>
      )
    case 'office':
      return (
        <>
          <HiringSection town={town} hiring={hiring} />
          <div className="flex flex-col border-line border-t pt-4">
            <ButtonLink tone="door" to="/town/map">
              <LabelText label={copy.chrome((catalog) => catalog.mapRowLink())} />
            </ButtonLink>
          </div>
        </>
      )
    case 'homes':
    case 'farm':
    case 'factory':
    case 'powerStation':
    case 'storage':
      return null
  }
}
