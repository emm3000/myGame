import { z } from 'zod'

export const DraftSchema = z.strictObject({
  wordId: z.string().min(1),
  fromLessonId: z.string().min(1),
  frame: z.string().min(1),
})

export type Draft = z.infer<typeof DraftSchema>
