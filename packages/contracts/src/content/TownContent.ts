import { z } from 'zod'
import { InstantSchema, QuantitySchema, WholeCountSchema } from '../platform/Wire'
import { TipKindSchema } from '../town/guidance/TipKind'
import { ResourceAmountsSchema } from '../town/ResourceAmounts'
import { ResourceKindSchema } from '../town/ResourceKind'
import { SeasonDurationPercentSchema } from '../town/SeasonDurationPercent'
import { SeasonKindSchema } from '../town/SeasonKind'

const TownSeasonsSchema = z.strictObject({
  epoch: InstantSchema,
  daysPerSeason: WholeCountSchema.positive(),
  productionPercent: z.record(
    SeasonKindSchema,
    z.record(ResourceKindSchema, WholeCountSchema.positive()),
  ),
  durationPercent: z.record(SeasonKindSchema, SeasonDurationPercentSchema),
})

const TipsContentSchema = z
  .array(TipKindSchema)
  .refine((tips) => new Set(tips).size === tips.length)

const WordNeedContentSchema = z.strictObject({
  fromLevel: WholeCountSchema.positive(),
  perLevel: WholeCountSchema.positive(),
  retainedFromLevel: WholeCountSchema.positive(),
})

export const TownContentSchema = z.strictObject({
  startingStocks: ResourceAmountsSchema,
  taxRatePerHour: QuantitySchema,
  basePeople: WholeCountSchema,
  cityPeople: WholeCountSchema.positive(),
  storageBaseCapacity: WholeCountSchema.positive(),
  sitesPerArea: WholeCountSchema.positive(),
  terrainBonusPerHour: QuantitySchema,
  waitingListCap: WholeCountSchema,
  wordNeed: WordNeedContentSchema,
  seasons: TownSeasonsSchema,
  tips: TipsContentSchema,
})

export type TownContent = z.infer<typeof TownContentSchema>
