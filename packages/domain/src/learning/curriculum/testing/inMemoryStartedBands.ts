import type { PlayerId } from '#player/PlayerId'
import { ok } from '#Result'
import type { StartedBand } from '../domain/StartedBand'
import type { StartedBands } from '../domain/StartedBands'

export type InMemoryStartedBands = StartedBands & {
  startedBandsOf(playerId: PlayerId): ReadonlyArray<StartedBand>
}

type OwnedStartedBand = StartedBand & {
  readonly playerId: PlayerId
}

export const inMemoryStartedBands = (): InMemoryStartedBands => {
  const stored: Array<OwnedStartedBand> = []
  return {
    startedBandsOf: (playerId) =>
      stored
        .filter((owned) => owned.playerId === playerId)
        .map(({ band, startedAt }) => ({ band, startedAt }))
        .sort((left, right) => left.band - right.band),
    save: async (playerId, { band, startedAt }) => {
      if (!stored.some((owned) => owned.playerId === playerId && owned.band === band)) {
        stored.push({ playerId, band, startedAt })
      }
      return ok(undefined)
    },
  }
}
