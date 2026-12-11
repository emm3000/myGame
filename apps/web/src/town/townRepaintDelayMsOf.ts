import { BuildingKindSchema, HireKindSchema } from '@mygame/contracts'
import { countdownRepaintDelayMsOf } from '../time/countdownRepaintDelayMsOf'
import { type HireEntries, hireReadySecondsOf } from './hireCardOf'
import type { LiveTown } from './liveTown'
import { placeReadySecondsOf } from './placeCardOf'

const readyMinutesOf = (town: LiveTown, hireEntries: HireEntries): ReadonlyArray<number | null> => [
  ...BuildingKindSchema.options.map((place) => placeReadySecondsOf(place, town)),
  ...HireKindSchema.options.map((hire) => hireReadySecondsOf(hire, hireEntries[hire], town)),
]

const countdownsOf = (town: LiveTown, hireEntries: HireEntries): ReadonlyArray<number | null> => [
  town.slot?.remainingSeconds ?? null,
  ...town.waitingList.map(({ remainingSeconds }) => remainingSeconds),
  town.lessonSlot?.remainingSeconds ?? null,
  town.hiringOrder?.remainingSeconds ?? null,
  town.job?.remainingSeconds ?? null,
  town.nextDueSeconds,
  town.seasonRemainingSeconds,
  ...readyMinutesOf(town, hireEntries),
]

const isRunning = (seconds: number | null): seconds is number => seconds !== null && seconds > 0

export function townRepaintDelayMsOf(town: LiveTown, hireEntries: HireEntries): number {
  return countdownRepaintDelayMsOf(Math.min(...countdownsOf(town, hireEntries).filter(isRunning)))
}
