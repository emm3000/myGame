import type { StopBuildingWork } from '@mygame/contracts'
import type { PlayerCopy } from '../copy/PlayerCopy'
import type { BuildSlotState } from '../design-system/BuildSlot'
import type { CancelAction } from '../design-system/CancelAction'
import type { WaitingUpgrade } from '../design-system/WaitingUpgrades'
import { finishTimeOf } from './finishTimeOf'
import type { LiveTown } from './liveTown'
import { placeNameOf } from './placeNameOf'
import type { TownWork } from './useTownWork'

export interface WorkStop {
  readonly work: TownWork
  readonly onStopped: () => void
}

function stopActionOf(
  copy: PlayerCopy,
  { work, onStopped }: WorkStop,
  target: StopBuildingWork,
): CancelAction {
  const stopOf = copy.chrome((catalog) =>
    catalog.townWorkStopOf({ place: placeNameOf(catalog, target.building), level: target.level }),
  )
  return {
    label: copy.chrome((catalog) => catalog.townWorkStop()),
    accessibleName: stopOf,
    isWaiting: work.isStopping,
    workingLine: copy.chrome((catalog) => catalog.shellSending()),
    onCancel: () => work.stop(target, onStopped),
  }
}

export function workSlotStateOf(copy: PlayerCopy, town: LiveTown, stop: WorkStop): BuildSlotState {
  const { slot } = town
  const title = copy.chrome((catalog) => catalog.townWorkTitle())
  if (slot === null) {
    return { kind: 'idle', title, invitation: copy.chrome((catalog) => catalog.townWorkIdle()) }
  }
  const place = {
    buildingName: copy.chrome((catalog) => placeNameOf(catalog, slot.building)),
    levelLabel: copy.chrome((catalog) => catalog.townLevel({ level: slot.level })),
  }
  if (slot.remainingSeconds <= 0) {
    return {
      kind: 'justFinished',
      title,
      message: copy.chrome((catalog) => catalog.townWorkDone()),
      ...place,
    }
  }
  return {
    kind: 'busy',
    title,
    remainingSeconds: slot.remainingSeconds,
    time: finishTimeOf(copy, slot.remainingSeconds, town.at),
    totalSeconds: slot.totalSeconds,
    finishedLabel: copy.chrome((catalog) => catalog.townWorkReady()),
    cancel: stopActionOf(copy, stop, { building: slot.building, level: slot.level }),
    refund: copy.chrome((catalog) => catalog.townWorkRefund()),
    ...place,
  }
}

export const waitingWorkOf = (
  copy: PlayerCopy,
  { waitingList, at }: LiveTown,
  stop: WorkStop,
): ReadonlyArray<WaitingUpgrade> =>
  waitingList.map(({ building, level, remainingSeconds }) => ({
    buildingName: copy.chrome((catalog) => placeNameOf(catalog, building)),
    levelLabel: copy.chrome((catalog) => catalog.townLevel({ level })),
    remainingSeconds,
    time: finishTimeOf(copy, remainingSeconds, at),
    cancel: stopActionOf(copy, stop, { building, level }),
    refund: copy.chrome((catalog) => catalog.townWorkRefund()),
  }))
