import { sentenceReadingOf } from '../../feedback/domain/sentenceReadingOf'

export type WrittenSpan = {
  readonly text: string
  readonly tokens: ReadonlyArray<string>
}

const wordOrTextBetween = /[\p{L}\p{M}\p{N}'‘’]+|[^\p{L}\p{M}\p{N}'‘’]+/gu

const comparedToken = /^(?:'|[\p{L}\p{M}\p{N}]+)$/u

export const writtenSpansOf = (sentence: string): ReadonlyArray<WrittenSpan> =>
  (sentence.match(wordOrTextBetween) ?? []).map((text) => ({
    text,
    tokens: sentenceReadingOf(text).filter((token) => comparedToken.test(token)),
  }))

export const comparedTokensOf = (sentence: string): ReadonlyArray<string> =>
  writtenSpansOf(sentence).flatMap(({ tokens }) => tokens)
