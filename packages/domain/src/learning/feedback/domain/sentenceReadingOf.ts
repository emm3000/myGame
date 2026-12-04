const typographicQuotes: ReadonlyArray<readonly [RegExp, string]> = [
  [/[‘’]/gu, "'"],
  [/[“”]/gu, '"'],
]

const token = /[\p{L}\p{M}\p{N}]+|[^\s\p{L}\p{M}\p{N}]/gu

const straightQuotesOf = (sentence: string): string =>
  typographicQuotes.reduce((text, [quote, straight]) => text.replace(quote, straight), sentence)

export const sentenceReadingOf = (sentence: string): ReadonlyArray<string> =>
  straightQuotesOf(sentence).toLowerCase().match(token) ?? []
