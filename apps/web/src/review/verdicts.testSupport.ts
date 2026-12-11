import type { ReviewVerdict } from '@mygame/contracts'

type RatedVerdict = Exclude<ReviewVerdict, { readonly kind: 'nearMiss' }>

type CorrectFields = Pick<
  Extract<RatedVerdict, { readonly kind: 'correct' }>,
  'word' | 'gloss' | 'dueAt' | 'stableWordCount' | 'retainedWordCount' | 'retainedLesson'
>

type WrongFields = Pick<
  Extract<RatedVerdict, { readonly kind: 'wrong' }>,
  'word' | 'gloss' | 'dueAt' | 'stableWordCount' | 'retainedWordCount'
>

export const correctVerdictOf = (fields: CorrectFields): ReviewVerdict =>
  ({ kind: 'correct', ...fields }) as ReviewVerdict

export const wrongVerdictOf = (fields: WrongFields): ReviewVerdict =>
  ({ kind: 'wrong', ...fields }) as ReviewVerdict
