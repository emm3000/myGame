import { z } from 'zod'

export const LessonContentSchema = z.strictObject({
  id: z.string().min(1),
  theme: z.string().min(1),
  wordIds: z.array(z.string().min(1)).min(1),
})

export type LessonContent = z.infer<typeof LessonContentSchema>
