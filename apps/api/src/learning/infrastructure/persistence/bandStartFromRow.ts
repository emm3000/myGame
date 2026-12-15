import { type BandStart, bandOf, type DomainError, Instant, ok, type Result } from '@mygame/domain'

export type StoredBandStart = {
  readonly band: number
  readonly startedAt: Date
}

export const bandStartFromRow = ({
  band,
  startedAt,
}: StoredBandStart): Result<BandStart, DomainError> => {
  const known = bandOf(band)
  if (!known.ok) {
    return known
  }
  return ok({ band: known.value, startedAt: Instant.fromEpochMilliseconds(startedAt.getTime()) })
}
