import type { ReviewAnswer, ReviewVerdict } from '@mygame/contracts'
import { useState } from 'react'
import { answerReview, type SendOutcomeWith } from '@/api/sendApi'
import { useSend } from '@/api/useSend'
import { hasReason } from './hasReason'
import type { ReviewWalk } from './useReviewWalk'

export type RatedVerdict = Extract<ReviewVerdict, { readonly kind: 'correct' | 'wrong' }>

export interface GivenAnswer {
  readonly sent: string
  readonly shown: string
}

export interface Answer {
  readonly isSending: boolean
  readonly hasFailed: boolean
  readonly isNearMiss: boolean
  readonly verdict: RatedVerdict | undefined
  readonly given: string
  readonly check: (answer: GivenAnswer) => void
}

const verdictOf = (
  outcome: SendOutcomeWith<ReviewAnswer> | undefined,
): ReviewVerdict | undefined => (outcome?.kind === 'accepted' ? outcome.reply.verdict : undefined)

const isRated = (verdict: ReviewVerdict | undefined): verdict is RatedVerdict =>
  verdict?.kind === 'correct' || verdict?.kind === 'wrong'

export function useAnswer(wordId: string, { isLeaving, leaveOnceReadAgain }: ReviewWalk): Answer {
  const [given, setGiven] = useState('')
  const [isNearMiss, setIsNearMiss] = useState(false)

  const sendAnswer = async ({
    sent,
    shown,
  }: GivenAnswer): Promise<SendOutcomeWith<ReviewAnswer>> => {
    setGiven(shown)
    const outcome = await answerReview(wordId, { answer: sent })
    const answered = verdictOf(outcome)
    if (answered?.kind === 'nearMiss') {
      setIsNearMiss(true)
    }
    const isNowASentence = answered?.kind === 'comparison'
    if (hasReason(outcome) || isNowASentence) {
      leaveOnceReadAgain()
    }
    return outcome
  }

  const { isSending, outcome, send } = useSend(sendAnswer)
  const verdict = verdictOf(outcome)
  return {
    isSending: isSending || isLeaving,
    hasFailed: outcome?.kind === 'refused' && !hasReason(outcome),
    isNearMiss,
    verdict: isRated(verdict) ? verdict : undefined,
    given,
    check: send,
  }
}
