import type { DomainError } from '#DomainError'
import type { CardRepository } from '#learning/domain/CardRepository'
import type { PlayerId } from '#player/PlayerId'
import { ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import type { TownReader, TownWithSchool } from '../domain/TownReader'
import type { TownRepository } from '../domain/TownRepository'
import type { TipKind } from '../guidance/domain/TipKind'

export type TownReaderStores = {
  readonly towns: Pick<TownRepository, 'townOf'>
  readonly cards: Pick<CardRepository, 'cardsOf'>
  readonly seenTips: { seenTipsOf(playerId: PlayerId): Promise<ReadonlyArray<TipKind>> }
  readonly seenTowns: { seenAtOf(playerId: PlayerId): Promise<Instant | undefined> }
}

export const inMemoryTownReader = (stores: TownReaderStores): TownReader => ({
  townWithSchoolOf: async (playerId): Promise<Result<TownWithSchool | undefined, DomainError>> => {
    const town = await stores.towns.townOf(playerId)
    if (!town.ok) {
      return town
    }
    if (town.value === undefined) {
      return ok(undefined)
    }
    const cards = await stores.cards.cardsOf(playerId)
    if (!cards.ok) {
      return cards
    }
    return ok({
      town: town.value,
      cards: cards.value,
      seenTips: await stores.seenTips.seenTipsOf(playerId),
      seenAt: await stores.seenTowns.seenAtOf(playerId),
    })
  },
})
