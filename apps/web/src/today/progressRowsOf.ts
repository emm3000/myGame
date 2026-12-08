import type { ChromeCatalog, PlayerCopy } from '../copy/PlayerCopy'
import type { SlotCountdown } from '../design-system/CountdownLine'
import type { Label } from '../design-system/Label'
import { finishTimeOf } from '../town/finishTimeOf'
import { hireWordsOf } from '../town/hireWordsOf'
import { lessonCountdownOf } from '../town/lessonCountdownOf'
import type { LiveJob, LiveTown } from '../town/liveTown'
import { placeNameOf } from '../town/placeNameOf'

export type ProgressRow =
  | { readonly kind: 'lesson'; readonly countdown: SlotCountdown; readonly lessonId: string }
  | { readonly kind: 'work' | 'hiring' | 'job'; readonly countdown: SlotCountdown }

function lessonRowOf(copy: PlayerCopy, town: LiveTown): ProgressRow | undefined {
  const { lessonSlot } = town
  const isFirstCard = town.overview.nextStep.kind === 'lessonRunning'
  return lessonSlot === null || isFirstCard
    ? undefined
    : {
        kind: 'lesson',
        countdown: lessonCountdownOf(copy, lessonSlot, town),
        lessonId: lessonSlot.lessonId,
      }
}

const countdownOf = (
  copy: PlayerCopy,
  words: Label,
  remainingSeconds: number,
  { at }: LiveTown,
): SlotCountdown => ({ words, time: finishTimeOf(copy, remainingSeconds, at) })

function workRowOf(copy: PlayerCopy, town: LiveTown): ProgressRow | undefined {
  const { slot } = town
  if (slot === null) {
    return undefined
  }
  const words = copy.chrome((catalog) =>
    catalog.todayWorkReadyIn({ place: placeNameOf(catalog, slot.building), level: slot.level }),
  )
  return { kind: 'work', countdown: countdownOf(copy, words, slot.remainingSeconds, town) }
}

function hiringRowOf(copy: PlayerCopy, town: LiveTown): ProgressRow | undefined {
  const { hiringOrder } = town
  if (hiringOrder === null) {
    return undefined
  }
  const { hire, delivered, count, remainingSeconds } = hiringOrder
  const words = copy.chrome((catalog) =>
    catalog.todayHiringReadyIn({ hires: hireWordsOf(hire).name(catalog), delivered, count }),
  )
  return { kind: 'hiring', countdown: countdownOf(copy, words, remainingSeconds, town) }
}

const jobWords: Readonly<Record<LiveJob['phase'], (catalog: ChromeCatalog) => string>> = {
  outbound: (catalog) => catalog.todayJobOnTheWay(),
  working: (catalog) => catalog.todayJobWorking(),
  returning: (catalog) => catalog.todayJobComingBack(),
}

function jobRowOf(copy: PlayerCopy, town: LiveTown): ProgressRow | undefined {
  const { job } = town
  if (job === null) {
    return undefined
  }
  const words = copy.chrome(jobWords[job.phase])
  return { kind: 'job', countdown: countdownOf(copy, words, job.remainingSeconds, town) }
}

export const progressRowsOf = (copy: PlayerCopy, town: LiveTown): ReadonlyArray<ProgressRow> =>
  [
    lessonRowOf(copy, town),
    workRowOf(copy, town),
    hiringRowOf(copy, town),
    jobRowOf(copy, town),
  ].filter((row) => row !== undefined)
