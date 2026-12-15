import type { WordComparison } from '@mygame/domain'

type PresentedComparison = {
  readonly word: string
  readonly frame: Array<{ text: string; isMissed: boolean }>
  readonly typed: Array<{ text: string; isExtra: boolean }>
}

export const presentSentenceComparison = ({
  word,
  frame,
  typed,
}: WordComparison): PresentedComparison => ({ word, frame: [...frame], typed: [...typed] })
