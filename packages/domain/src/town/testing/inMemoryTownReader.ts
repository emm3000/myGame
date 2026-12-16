import type { DomainError } from '#DomainError'
import type { CardRepository } from '#learning/domain/CardRepository'
import { ok, type Result } from '#Result'
import type { TownReader, TownWithSchool } from '../domain/TownReader'
import type { TownRepository } from '../domain/TownRepository'

export type TownReaderStores = {
  readonly towns: Pick<TownRepository, 'townOf'>
  readonly cards: Pick<CardRepository, 'cardsOf'>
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
    return ok({ town: town.value, cards: cards.value })
  },
})
