import { z } from 'zod'
import { DurationSecondsSchema, QuantitySchema, WholeCountSchema } from '../platform/Wire'
import { ResourceAmountsSchema } from '../town/ResourceAmounts'

const LevelTermsSchema = z.strictObject({
  level: z.number().int().positive(),
  cost: ResourceAmountsSchema,
  durationSeconds: DurationSecondsSchema,
  people: WholeCountSchema,
})

const levelsWith = <Effect extends z.ZodType>(effect: Effect) =>
  z.array(LevelTermsSchema.extend({ effect })).min(1)

const ProducerLevelsSchema = levelsWith(z.strictObject({ ratePerHour: QuantitySchema }))

export const BuildingContentSchema = z.discriminatedUnion('building', [
  z.strictObject({
    building: z.literal('homes'),
    levels: levelsWith(z.strictObject({ peopleSupplied: WholeCountSchema })),
  }),
  z.strictObject({ building: z.literal('farm'), levels: ProducerLevelsSchema }),
  z.strictObject({ building: z.literal('factory'), levels: ProducerLevelsSchema }),
  z.strictObject({ building: z.literal('powerStation'), levels: ProducerLevelsSchema }),
  z.strictObject({
    building: z.literal('storage'),
    levels: levelsWith(z.strictObject({ capacity: WholeCountSchema.positive() })),
  }),
  z.strictObject({ building: z.literal('school'), levels: z.array(LevelTermsSchema).min(1) }),
  z.strictObject({ building: z.literal('office'), levels: z.array(LevelTermsSchema).min(1) }),
])

export type BuildingContent = z.infer<typeof BuildingContentSchema>
