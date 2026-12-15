import { commonTokensOf } from './commonTokensOf'
import { comparedTokensOf, type WrittenSpan, writtenSpansOf } from './comparedTokensOf'

export type FrameWordSpan = {
  readonly text: string
  readonly isMissed: boolean
}

export type TypedWordSpan = {
  readonly text: string
  readonly isExtra: boolean
}

export type SentenceComparison = {
  readonly frame: ReadonlyArray<FrameWordSpan>
  readonly typed: ReadonlyArray<TypedWordSpan>
}

export const isSameSentence = (frame: string, typed: string): boolean => {
  const frameTokens = comparedTokensOf(frame)
  const typedTokens = comparedTokensOf(typed)
  return (
    frameTokens.length === typedTokens.length &&
    frameTokens.every((token, index) => token === typedTokens[index])
  )
}

type MarkedSpan = {
  readonly text: string
  readonly isMarked: boolean
}

const markedSpansOf = (
  spans: ReadonlyArray<WrittenSpan>,
  commonIndexes: ReadonlySet<number>,
): ReadonlyArray<MarkedSpan> => {
  let tokensBefore = 0
  return spans.map(({ text, tokens }) => {
    const firstIndex = tokensBefore
    tokensBefore += tokens.length
    return { text, isMarked: tokens.some((_, offset) => !commonIndexes.has(firstIndex + offset)) }
  })
}

export const sentenceComparisonOf = (frame: string, typed: string): SentenceComparison => {
  const common = commonTokensOf(comparedTokensOf(frame), comparedTokensOf(typed))
  return {
    frame: markedSpansOf(writtenSpansOf(frame), common.frameIndexes).map(({ text, isMarked }) => ({
      text,
      isMissed: isMarked,
    })),
    typed: markedSpansOf(writtenSpansOf(typed), common.typedIndexes).map(({ text, isMarked }) => ({
      text,
      isExtra: isMarked,
    })),
  }
}
