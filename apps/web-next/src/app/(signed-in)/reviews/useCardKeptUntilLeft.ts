import { useState } from 'react'
import type { CardOnScreen } from './CardOnScreen'

export interface KeptCard {
  readonly card: CardOnScreen | undefined
  readonly cardsBefore: number
  readonly leaveCard: () => void
}

export function useCardKeptUntilLeft(firstDue: CardOnScreen | undefined): KeptCard {
  const [card, setCard] = useState<CardOnScreen>()
  const [cardsBefore, setCardsBefore] = useState(0)

  const keepThroughNewReads = setCard
  if (card === undefined && firstDue !== undefined) {
    keepThroughNewReads(firstDue)
  }

  const leaveCard = (): void => {
    setCard(undefined)
    setCardsBefore((count) => count + 1)
  }

  return { card, cardsBefore, leaveCard }
}
