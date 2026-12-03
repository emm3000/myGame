import { z } from 'zod'

export const DraftBriefSchema = z.strictObject({
  wordId: z.string(),
  lemma: z.string(),
  partOfSpeech: z.string(),
  glossEs: z.string().nullable(),
  definition: z.string().nullable(),
  frames: z.array(z.string()),
  fromLessonId: z.string(),
  cardWords: z.array(z.string()),
  frameWords: z.array(z.string()),
})

export type DraftBrief = z.infer<typeof DraftBriefSchema>
