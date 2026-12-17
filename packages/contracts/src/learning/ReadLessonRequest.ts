import { z } from 'zod'

export const ReadLessonRequestSchema = z.object({
  lessonId: z.string().min(1),
})

export type ReadLessonRequest = z.infer<typeof ReadLessonRequestSchema>
