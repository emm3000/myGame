import { allOk, type BandStart, type DomainError, type Result } from '@mygame/domain'
import { asc, type Column, eq, type SQL } from 'drizzle-orm'
import { z } from 'zod'
import { jsonAggregateOf } from '#platform/infrastructure/persistence/jsonAggregateOf'
import { bandStartFromRow } from './bandStartFromRow'
import { bandStarts } from './learningTables'

const AggregatedBandStartsSchema = z.array(
  z.strictObject({
    band: z.number().int(),
    startedAt: z.string().transform((iso) => new Date(iso)),
  }),
)

export const aggregatedBandStartsOf = (playerId: Column): SQL<unknown> =>
  jsonAggregateOf(
    bandStarts,
    { band: bandStarts.band, startedAt: bandStarts.startedAt },
    eq(bandStarts.playerId, playerId),
    asc(bandStarts.band),
  )

export const bandStartsFrom = (aggregate: unknown): Result<ReadonlyArray<BandStart>, DomainError> =>
  allOk(AggregatedBandStartsSchema.parse(aggregate).map((row) => bandStartFromRow(row)))
