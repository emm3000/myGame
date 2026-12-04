import { lemmaWordsOf } from '@mygame/domain'
import { frameGap } from '../infrastructure/json/frameGap'

export const lemmaPatternOf = (lemma: string): RegExp =>
  new RegExp(`\\b${lemmaWordsOf(lemma).join('\\s+')}\\b`, 'i')

export const lemmaGapsOf = (lemma: string): string =>
  lemmaWordsOf(lemma)
    .map(() => frameGap)
    .join(' ')

export const gappedFrameOf = (lemma: string, frame: string): string =>
  frame.replace(lemmaPatternOf(lemma), lemmaGapsOf(lemma))
