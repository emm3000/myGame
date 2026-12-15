import type { DueReview, ReviewHint, ReviewVerdict } from '@mygame/contracts'
import { useRef, useState } from 'react'
import type { ApiClient, ApiRefusal } from '../api/apiClient'

export type DrawnReview = Exclude<DueReview, { readonly mode: 'sentence' }>

export type RatedVerdict = Extract<ReviewVerdict, { readonly kind: 'correct' | 'wrong' }>

export type Choice = Extract<DueReview, { readonly mode: 'recognition' }>['choices'][number]

export interface GivenAnswer {
  readonly verdict: RatedVerdict
  readonly given: string
}

interface Session {
  readonly card: DrawnReview | undefined
  readonly dueCount: number | undefined
  readonly typed: string
  readonly choice: Choice | undefined
  readonly hint: ReviewHint | undefined
  readonly isNearMiss: boolean
  readonly answered: GivenAnswer | undefined
}

const freshSession: Session = {
  card: undefined,
  dueCount: undefined,
  typed: '',
  choice: undefined,
  hint: undefined,
  isNearMiss: false,
  answered: undefined,
}

export interface ReviewHandle {
  readonly card: DrawnReview | undefined
  readonly dueCount: number
  readonly walked: number
  readonly isDealt: boolean
  readonly typed: string
  readonly choice: Choice | undefined
  readonly hint: ReviewHint | undefined
  readonly isNearMiss: boolean
  readonly answered: GivenAnswer | undefined
  readonly isWaiting: boolean
  readonly refusal: ApiRefusal | undefined
  readonly type: (typed: string) => void
  readonly choose: (choice: Choice) => void
  readonly askHint: () => void
  readonly check: () => void
  readonly next: () => void
}

interface Answer {
  readonly sent: string
  readonly given: string
}

const isDrawn = (review: DueReview): review is DrawnReview => review.mode !== 'sentence'

function answerOf(card: DrawnReview, session: Session): Answer | undefined {
  if (card.mode === 'recall') {
    return session.typed === '' ? undefined : { sent: session.typed, given: session.typed }
  }
  if (session.choice === undefined) {
    return undefined
  }
  return { sent: session.choice.choiceId, given: session.choice.gloss }
}

export function useReview(
  apiClient: ApiClient,
  due: ReadonlyArray<DueReview>,
  reread: () => Promise<void>,
): ReviewHandle {
  const [session, setSession] = useState<Session>(freshSession)
  const [walked, setWalked] = useState(0)
  const [isDealt, setIsDealt] = useState(false)
  const [isWaiting, setIsWaiting] = useState(false)
  const [refusal, setRefusal] = useState<ApiRefusal>()
  const isInFlight = useRef(false)
  const card = session.card ?? due.find(isDrawn)

  const holding = (change: Partial<Session>): void => {
    setSession((current) => ({
      ...current,
      card: current.card ?? card,
      dueCount: current.dueCount ?? due.length,
      ...change,
    }))
  }

  const sending = async (call: () => Promise<void>): Promise<void> => {
    if (isInFlight.current) {
      return
    }
    isInFlight.current = true
    setIsWaiting(true)
    setRefusal(undefined)
    await call()
    isInFlight.current = false
    setIsWaiting(false)
  }

  const askHint = (): void => {
    if (card === undefined) {
      return
    }
    void sending(async () => {
      const outcome = await apiClient.reviewHint(card.wordId)
      if (!outcome.ok) {
        setRefusal(outcome.refusal)
        return
      }
      holding({ hint: outcome.value })
    })
  }

  const check = (): void => {
    const answer = card === undefined ? undefined : answerOf(card, session)
    if (card === undefined || answer === undefined) {
      return
    }
    void sending(async () => {
      const outcome = await apiClient.answerReview({ wordId: card.wordId, answer: answer.sent })
      if (!outcome.ok) {
        setRefusal(outcome.refusal)
        return
      }
      await reread()
      const { verdict } = outcome.value
      if (verdict.kind === 'nearMiss') {
        holding({ isNearMiss: true })
        return
      }
      if (verdict.kind === 'comparison' || verdict.kind === 'close') {
        setSession(freshSession)
        return
      }
      holding({ isNearMiss: false, answered: { verdict, given: answer.given } })
    })
  }

  return {
    card,
    dueCount: session.dueCount ?? due.length,
    walked,
    isDealt,
    typed: session.typed,
    choice: session.choice,
    hint: session.hint,
    isNearMiss: session.isNearMiss,
    answered: session.answered,
    isWaiting,
    refusal,
    type: (typed) => holding({ typed }),
    choose: (choice) => holding({ choice }),
    askHint,
    check,
    next: () => {
      setIsDealt(session.answered?.verdict.kind === 'correct')
      setSession(freshSession)
      setWalked((count) => count + 1)
      setRefusal(undefined)
    },
  }
}
