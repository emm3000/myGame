import type { LessonWord } from '../../domain/Lesson'
import type { FrameLearner } from './FrameLearner'
import type { FrameToken } from './FrameToken'
import { frameSpanOf, tokensOrWholeFrameOf, type Withholding } from './frameSpansOf'
import type { KeepGoingSpan, KeepGoingSpans } from './KeepGoingSpan'
import type { WordFrame } from './WordFrame'

export const readWordSpansOf = (
  word: LessonWord,
  { frame }: WordFrame,
  learner: FrameLearner,
  isWithheld: Withholding,
): KeepGoingSpans => {
  const readWordSpanOf = (token: FrameToken): KeepGoingSpan => ({
    ...frameSpanOf(token, learner, isWithheld),
    isReadWord: token.wordId === word.id,
  })
  const [first, ...rest] = tokensOrWholeFrameOf(
    frame,
    learner.lessons.frameTokensOf(word.id, frame),
  )
  return [readWordSpanOf(first), ...rest.map(readWordSpanOf)]
}
