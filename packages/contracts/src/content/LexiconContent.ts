import { z } from 'zod'
import { HomographsSchema } from './Homographs'
import { NoCardSenseSchema } from './NoCardSense'

export const MAXIMUM_FRAMES = 3

const AnchorFrameSchema = z.strictObject({
  frame: z.string().min(1),
  gappedFrame: z.string().min(1),
  noCardSense: NoCardSenseSchema.optional(),
})

const LaterFrameSchema = z.strictObject({
  frame: z.string().min(1),
  gappedFrame: z.string().min(1),
  fromLessonId: z.string().min(1),
  noCardSense: NoCardSenseSchema.optional(),
})

const FramesSchema = z
  .tuple([AnchorFrameSchema], LaterFrameSchema)
  .refine((frames) => frames.length <= MAXIMUM_FRAMES, {
    error: `A word holds at most ${MAXIMUM_FRAMES} frames`,
  })

const LexiconEntrySchema = z
  .strictObject({
    id: z.string().min(1),
    lemma: z.string().min(1),
    partOfSpeech: z.enum(['noun', 'verb', 'adjective', 'adverb', 'phrase']),
    frames: FramesSchema,
    gloss: z.strictObject({ es: z.string().min(1).optional() }),
    definition: z.string().min(1).optional(),
    acceptedForms: z.array(z.string().min(1)).optional(),
    homographs: HomographsSchema.optional(),
    isOffList: z.literal(true).optional(),
    inflectedForms: z.array(z.string().min(1)).min(1).optional(),
    source: z.enum(['phave', 'phrase', 'work']).optional(),
  })
  .refine(({ source, partOfSpeech }) => (source === 'phrase') === (partOfSpeech === 'phrase'), {
    error: 'A phrase unit, and only a phrase unit, is filed under the phrase part of speech',
    path: ['partOfSpeech'],
  })

export const LexiconContentSchema = z.array(LexiconEntrySchema).min(1)

export type LexiconContent = z.infer<typeof LexiconContentSchema>
