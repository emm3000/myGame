import type { Call } from './Call'
import { isLastLine } from './isLastLine'

export const isGoodbyeDue = ({ replyCount, phraseWordIds, saidWordIds }: Call): boolean =>
  isLastLine(
    replyCount,
    phraseWordIds.every((wordId) => saidWordIds.includes(wordId)),
  )
