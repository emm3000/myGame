import {
  type DomainError,
  type Instant,
  type MemoryTerms,
  nextDueAtOf,
  ok,
  type Result,
  type TipKind,
  type TownCatalog,
  type TownReading,
  tipOf,
} from '@mygame/domain'

export type GuidanceView = {
  readonly tip: TipKind | null
  readonly nextDueAt: Instant | null
}

export const gatherGuidanceView = (
  reading: TownReading,
  catalog: TownCatalog,
  memoryTerms: MemoryTerms,
): Result<GuidanceView, DomainError> => {
  const tip = tipOf(reading, catalog)
  if (!tip.ok) {
    return tip
  }
  const nextDueAt = nextDueAtOf(reading.cards, reading.at, memoryTerms)
  if (!nextDueAt.ok) {
    return nextDueAt
  }
  return ok({ tip: tip.value ?? null, nextDueAt: nextDueAt.value })
}
