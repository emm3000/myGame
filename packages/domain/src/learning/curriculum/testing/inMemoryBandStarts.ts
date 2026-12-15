import type { PlayerId } from '#player/PlayerId'
import { ok } from '#Result'
import type { BandStart } from '../domain/BandStart'
import type { BandStartRepository } from '../domain/BandStartRepository'

export type OwnedBandStart = {
  readonly playerId: PlayerId
  readonly start: BandStart
}

export const inMemoryBandStarts = (
  existing: ReadonlyArray<OwnedBandStart>,
): BandStartRepository => {
  const stored = [...existing]
  return {
    bandStartsOf: async (playerId) =>
      ok(
        stored
          .filter((owned) => owned.playerId === playerId)
          .map(({ start }) => start)
          .sort((left, right) => left.band - right.band),
      ),
    save: async (playerId, start) => {
      if (!stored.some((owned) => owned.playerId === playerId && owned.start.band === start.band)) {
        stored.push({ playerId, start })
      }
      return ok(undefined)
    },
  }
}
