import { BuildingKindSchema } from '@mygame/contracts'
import { countdownRepaintDelayMsOf } from '../time/countdownRepaintDelayMsOf'
import type { LiveTown } from './liveTown'
import { placeReadySecondsOf } from './placeCardOf'

const countdownsOf = (town: LiveTown): ReadonlyArray<number | null> => [
  town.slot?.remainingSeconds ?? null,
  ...town.waitingList.map(({ remainingSeconds }) => remainingSeconds),
  town.seasonRemainingSeconds,
  ...BuildingKindSchema.options.map((place) => placeReadySecondsOf(place, town)),
]

const isRunning = (seconds: number | null): seconds is number => seconds !== null && seconds > 0

export function townRepaintDelayMsOf(town: LiveTown): number {
  return countdownRepaintDelayMsOf(Math.min(...countdownsOf(town).filter(isRunning)))
}
