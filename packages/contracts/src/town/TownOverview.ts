import { z } from 'zod'
import {
  BuildingLevelSchema,
  DurationSecondsSchema,
  InstantSchema,
  QuantitySchema,
  WholeCountSchema,
} from '../platform/Wire'
import { BuildingKindSchema } from './building/BuildingKind'
import { BuildingWorkSchema } from './building/BuildingWork'
import { NeededWordKindSchema } from './building/NeededWordKind'
import { EarnedSkillSchema } from './EarnedSkill'
import { ResourceAmountsSchema } from './ResourceAmounts'
import { ResourceKindSchema } from './ResourceKind'
import { SeasonDurationPercentSchema } from './SeasonDurationPercent'
import { SeasonKindSchema } from './SeasonKind'
import { SiteAddressSchema } from './SiteAddress'
import { TerrainSchema } from './Terrain'

const StockSchema = z.strictObject({
  amount: WholeCountSchema,
  ratePerHour: QuantitySchema,
  capacity: WholeCountSchema,
  fullAt: InstantSchema.nullable(),
})

const WordsNeededSchema = z.strictObject({
  count: WholeCountSchema.positive(),
  standing: NeededWordKindSchema,
})

const NextLevelSchema = z.strictObject({
  level: BuildingLevelSchema,
  cost: ResourceAmountsSchema,
  durationSeconds: DurationSecondsSchema,
  people: WholeCountSchema,
  wordsNeeded: WordsNeededSchema.nullable(),
})

const BuildingStateSchema = z.strictObject({
  level: WholeCountSchema,
  nextLevel: NextLevelSchema.nullable(),
})

const TownSeasonSchema = z.strictObject({
  kind: SeasonKindSchema,
  year: WholeCountSchema.positive(),
  endsAt: InstantSchema,
  productionPercent: z
    .record(ResourceKindSchema, WholeCountSchema.positive())
    .meta({ required: ResourceKindSchema.options }),
  durationPercent: SeasonDurationPercentSchema,
})

export const TownOverviewSchema = z
  .strictObject({
    name: z.string().min(1),
    label: z.enum(['town', 'city']),
    site: SiteAddressSchema,
    terrain: TerrainSchema,
    season: TownSeasonSchema.nullable(),
    stocks: z
      .record(ResourceKindSchema, StockSchema)
      .meta({ required: ResourceKindSchema.options }),
    people: z.strictObject({
      supplied: WholeCountSchema,
      free: WholeCountSchema,
      atWork: WholeCountSchema,
    }),
    buildings: z
      .record(BuildingKindSchema, BuildingStateSchema)
      .meta({ required: BuildingKindSchema.options }),
    work: z.strictObject({
      slot: z.lazy(() => BuildingWorkSchema).nullable(),
      waitingList: z.array(BuildingWorkSchema),
      cap: WholeCountSchema,
    }),
    skills: z.array(EarnedSkillSchema),
    stableWordCount: WholeCountSchema,
    retainedWordCount: WholeCountSchema,
    readAt: InstantSchema,
  })
  .meta({ id: 'TownOverview' })

export type TownOverview = z.infer<typeof TownOverviewSchema>
