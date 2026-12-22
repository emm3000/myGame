import type { ReviewHint } from '@mygame/contracts'
import { askForHint, type SendOutcomeWith } from '@/api/sendApi'
import { useSend } from '@/api/useSend'
import { isReviewGone } from './isReviewGone'
import type { ReviewWalk } from './useReviewWalk'

export interface HintOnRequest {
  readonly isAsking: boolean
  readonly hasFailed: boolean
  readonly hint: ReviewHint | undefined
  readonly ask: () => void
}

const readNothingAgain = (): void => undefined

export function useHint(wordId: string, { letGo }: ReviewWalk): HintOnRequest {
  const askOrLetGo = async (): Promise<SendOutcomeWith<ReviewHint>> => {
    const outcome = await askForHint(wordId)
    if (isReviewGone(outcome)) {
      letGo()
    }
    return outcome
  }

  const { isSending, outcome, send } = useSend(askOrLetGo, readNothingAgain)
  return {
    isAsking: isSending,
    hasFailed: outcome?.kind === 'refused' && !isReviewGone(outcome),
    hint: outcome?.kind === 'accepted' ? outcome.reply : undefined,
    ask: send,
  }
}
