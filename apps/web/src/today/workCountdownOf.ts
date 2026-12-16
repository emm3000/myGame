import type { PlayerCopy } from '../copy/PlayerCopy'
import type { SlotCountdown } from '../design-system/CountdownLine'
import { finishTimeOf } from '../town/finishTimeOf'
import type { LiveTown } from '../town/liveTown'
import { placeNameOf } from '../town/placeNameOf'

export function workCountdownOf(
  copy: PlayerCopy,
  { slot, at }: LiveTown,
): SlotCountdown | undefined {
  if (slot === null) {
    return undefined
  }
  return {
    words: copy.chrome((catalog) =>
      catalog.todayWorkReadyIn({ place: placeNameOf(catalog, slot.building), level: slot.level }),
    ),
    time: finishTimeOf(copy, slot.remainingSeconds, at),
  }
}
