import type { LessonWord } from '../../domain/Lesson'
import { type SentenceComparison, sentenceComparisonOf } from './sentenceComparisonOf'

export type WordComparison = SentenceComparison & { readonly word: string }

export const comparedFrameOf = (
  { frames }: LessonWord,
  shownFrame: string | null,
): string | undefined => frames.find(({ gappedFrame }) => gappedFrame === shownFrame)?.frame

export const wordComparisonOf = (
  { acceptedForms }: LessonWord,
  frame: string,
  typed: string,
): WordComparison => ({ word: acceptedForms[0], ...sentenceComparisonOf(frame, typed) })
