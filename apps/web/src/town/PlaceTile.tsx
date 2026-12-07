import type { BuildingKind } from '@mygame/contracts'
import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import { CardDoor } from '../design-system/CardDoor'
import { FormAlert } from '../design-system/FormAlert'
import type { Label } from '../design-system/Label'
import { LabelText } from '../design-system/LabelText'
import { PlaceArt } from '../design-system/PlaceArt'
import { raisedPlaceArtOf } from '../design-system/placeArtOf'
import { refusalLineOf } from '../refusals/refusalLineOf'
import type { LiveTown } from './liveTown'
import { placeTileOf } from './placeTileOf'
import type { BuildStart } from './useBuildStart'

export interface PlaceTileProps {
  readonly place: BuildingKind
  readonly town: LiveTown
  readonly levelBefore: number
  readonly buildStart: BuildStart
}

function TileStart({
  place,
  build,
  buildStart,
}: {
  readonly place: BuildingKind
  readonly build: Label | null
  readonly buildStart: BuildStart
}): ReactElement | null {
  const copy = usePlayerCopy()
  const refused = buildStart.refused?.subject === place ? buildStart.refused : undefined
  if (build === null && refused === undefined) {
    return null
  }
  return (
    <div className="relative flex flex-col gap-2">
      {build !== null && (
        <Button
          type="button"
          tone="goOutlined"
          state={
            buildStart.startingBuilding === place
              ? { kind: 'working', line: copy.chrome((catalog) => catalog.shellSending()) }
              : { kind: 'can' }
          }
          onClick={() => buildStart.start(place)}
        >
          <LabelText label={build} />
        </Button>
      )}
      {refused !== undefined && (
        <FormAlert
          message={copy.fixedCopy((catalog) =>
            refusalLineOf(catalog, refused.refusal, refused.error),
          )}
        />
      )}
    </div>
  )
}

export function PlaceTile({ place, town, levelBefore, buildStart }: PlaceTileProps): ReactElement {
  const copy = usePlayerCopy()
  const nameId = useId()
  const { name, level, stateLines, build } = placeTileOf(copy, place, town)
  return (
    <li
      aria-labelledby={nameId}
      className="relative flex min-w-0 flex-col gap-3 rounded-lg border border-line-strong p-3"
    >
      <PlaceArt
        shapes={raisedPlaceArtOf(place, levelBefore, town.overview.buildings[place].level)}
        sizeClass="size-thumbnail"
      />
      <div className="flex flex-col gap-1 font-sans">
        <h2 id={nameId} className="m-0 text-ink text-title">
          <CardDoor to="/town/$building" params={{ building: place }}>
            <LabelText label={name} />
          </CardDoor>
        </h2>
        <p className="m-0 text-body text-ink">
          <LabelText label={level} />
        </p>
        {stateLines.map((line) => (
          <p key={line.text} className="m-0 text-caption text-ink-muted">
            <LabelText label={line} />
          </p>
        ))}
      </div>
      <TileStart place={place} build={build} buildStart={buildStart} />
    </li>
  )
}
