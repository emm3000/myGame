import type { BuildingKind } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { BuildSlot } from '../design-system/BuildSlot'
import { FormAlert } from '../design-system/FormAlert'
import { WaitingUpgrades } from '../design-system/WaitingUpgrades'
import { refusalLineOf } from '../refusals/refusalLineOf'
import { type WorkStop, waitingWorkOf, workSlotStateOf } from './buildingWorkOf'
import type { LiveTown } from './liveTown'

export function PlaceWork({
  place,
  town,
  stop,
}: {
  readonly place: BuildingKind
  readonly town: LiveTown
  readonly stop: WorkStop
}): ReactElement {
  const copy = usePlayerCopy()
  const { stopRefused } = stop.work
  const refused = stopRefused?.subject.building === place ? stopRefused : undefined
  const waitingList = town.waitingList.filter(({ building }) => building === place)
  return (
    <>
      {town.slot?.building === place && (
        <BuildSlot state={workSlotStateOf(copy, town.slot, town.at, stop)} />
      )}
      {waitingList.length > 0 && (
        <WaitingUpgrades
          title={copy.chrome((catalog) => catalog.townWorkWaitingList())}
          upgrades={waitingWorkOf(copy, { ...town, waitingList }, stop)}
          finishedLabel={copy.chrome((catalog) => catalog.townWorkReady())}
        />
      )}
      {refused !== undefined && (
        <FormAlert
          message={copy.fixedCopy((catalog) =>
            refusalLineOf(catalog, refused.refusal, refused.error),
          )}
        />
      )}
    </>
  )
}
