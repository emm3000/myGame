import { isLessonPlacedOut } from '../../curriculum/domain/isLessonPlacedOut'
import type { WordId } from '../../domain/Lesson'
import type { SupportText } from '../../scaffold/domain/supportTextOf'
import type { WordSupport } from '../../scaffold/domain/WordSupport'
import { wordSupportOf } from '../../scaffold/domain/wordSupportOf'
import type { FrameLearner } from './FrameLearner'
import type { FrameSpan, FrameSpans } from './FrameSpan'
import type { FrameToken } from './FrameToken'

export type Withholding = (wordId: WordId, support: SupportText) => boolean

export const withholdingNothing: Withholding = () => false

const supportOf = (
  wordId: WordId,
  { cards, placedOutBands, scaffold, lessons }: FrameLearner,
): WordSupport | null => {
  const lesson = lessons.lessonOfWord(wordId)
  const word = lesson?.words.find(({ id }) => id === wordId)
  if (lesson === undefined || word === undefined) {
    return null
  }
  const isPlacedOut = isLessonPlacedOut(lesson, placedOutBands, lessons)
  return wordSupportOf(word, cards.get(wordId), isPlacedOut, scaffold)
}

export const frameSpanOf = (
  { text, wordId }: FrameToken,
  learner: FrameLearner,
  isWithheld: Withholding,
): FrameSpan => {
  if (wordId === null) {
    return { text, support: null }
  }
  const support = supportOf(wordId, learner)
  return { text, support: support === null || isWithheld(wordId, support) ? null : support }
}

export const tokensOrWholeFrameOf = (
  frame: string,
  tokens: ReadonlyArray<FrameToken> | undefined,
): readonly [FrameToken, ...ReadonlyArray<FrameToken>] => {
  const [first, ...rest] = tokens ?? []
  return first === undefined ? [{ text: frame, wordId: null }] : [first, ...rest]
}

export const frameSpansOf = (
  frame: string,
  tokens: ReadonlyArray<FrameToken> | undefined,
  learner: FrameLearner,
  isWithheld: Withholding,
): FrameSpans => {
  const [first, ...rest] = tokensOrWholeFrameOf(frame, tokens)
  return [
    frameSpanOf(first, learner, isWithheld),
    ...rest.map((token) => frameSpanOf(token, learner, isWithheld)),
  ]
}
