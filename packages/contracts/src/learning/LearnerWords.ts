import { z } from 'zod'
import { WholeCountSchema } from '../platform/Wire'
import { WordStandingSchema } from './WordStanding'

const SentenceSpanSchema = z
  .strictObject({
    text: z.string().min(1),
    isReadWord: z.boolean(),
  })
  .meta({ id: 'SentenceSpan' })

const LearnerWordSchema = z
  .strictObject({
    wordId: z.string().min(1),
    standing: WordStandingSchema,
    word: z.string().min(1),
    meaning: z.string().min(1),
    sentence: z.array(SentenceSpanSchema).min(1),
  })
  .meta({ id: 'LearnerWord' })

const WordToWorkOnSchema = z
  .strictObject({
    wordId: z.string().min(1),
    missed: WholeCountSchema.positive(),
    of: WholeCountSchema.positive(),
  })
  .meta({ id: 'WordToWorkOn' })

const KeptCountsSchema = z
  .strictObject({
    recall: WholeCountSchema,
    hold: WholeCountSchema,
    retained: WholeCountSchema,
  })
  .meta({ id: 'KeptCounts' })

export const LearnerWordsSchema = z
  .strictObject({
    words: z.array(LearnerWordSchema),
    toWorkOn: z.array(WordToWorkOnSchema),
    toWorkOnKeptCount: WholeCountSchema,
    learnedLast: z.array(z.string().min(1)),
    keptCounts: KeptCountsSchema,
  })
  .meta({ id: 'LearnerWords' })

export type LearnerWords = z.infer<typeof LearnerWordsSchema>
