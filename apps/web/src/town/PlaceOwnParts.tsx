import type { BuildingKind } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { ButtonLink } from '../design-system/ButtonLink'
import { LabelText } from '../design-system/LabelText'

export function PlaceOwnParts({ place }: { readonly place: BuildingKind }): ReactElement | null {
  const copy = usePlayerCopy()
  switch (place) {
    case 'school':
      return (
        <ButtonLink tone="door" to="/learn">
          <LabelText label={copy.chrome((catalog) => catalog.schoolGoToLessons())} />
        </ButtonLink>
      )
    case 'homes':
    case 'farm':
    case 'factory':
    case 'powerStation':
    case 'storage':
    case 'office':
      return null
  }
}
