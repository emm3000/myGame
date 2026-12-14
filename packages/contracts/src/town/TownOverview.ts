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
import { TipKindSchema } from './guidance/TipKind'
import { HireKindSchema } from './hiring/HireKind'
import { TownJobSchema } from './jobs/TownJob'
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

const HiringOrderStateSchema = z.strictObject({
  hire: HireKindSchema,
  count: WholeCountSchema.positive(),
  delivered: WholeCountSchema,
  secondsPerHire: DurationSecondsSchema.positive(),
  startedAt: InstantSchema,
  endsAt: InstantSchema,
})

const HireTermsStateSchema = z.strictObject({
  cost: ResourceAmountsSchema,
  secondsPerHire: DurationSecondsSchema.positive(),
  people: WholeCountSchema,
  requiredOfficeLevel: WholeCountSchema.positive(),
})

const AwaySchema = z.strictObject({ gained: ResourceAmountsSchema })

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
    hiring: z.strictObject({
      order: HiringOrderStateSchema.nullable(),
      hires: z.record(HireKindSchema, WholeCountSchema).meta({ required: HireKindSchema.options }),
      terms: z
        .record(HireKindSchema, HireTermsStateSchema)
        .meta({ required: HireKindSchema.options }),
    }),
    job: z.lazy(() => TownJobSchema).nullable(),
    skills: z.array(EarnedSkillSchema),
    stableWordCount: WholeCountSchema,
    retainedWordCount: WholeCountSchema,
    tip: TipKindSchema.nullable(),
    away: AwaySchema.nullable(),
    readAt: InstantSchema,
  })
  .meta({ id: 'TownOverview' })

export type TownOverview = z.infer<typeof TownOverviewSchema>
