import { z } from 'zod'

const StoryUnitSchema = z.strictObject({
  wordId: z.string().min(1),
  forms: z.tuple([z.string().min(1)], z.string().min(1)),
  allowsWordsBetween: z.boolean(),
})

export const StoryContentSchema = z.strictObject({
  id: z.string().min(1),
  firstLine: z.string().min(1),
  units: z.array(StoryUnitSchema).min(1),
})

export type StoryContent = z.infer<typeof StoryContentSchema>
