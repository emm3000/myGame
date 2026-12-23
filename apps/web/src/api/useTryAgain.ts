import { useState, useTransition } from 'react'
import { isApiAnswering } from './isApiAnswering'

export interface TryAgain {
  readonly isTrying: boolean
  readonly tryAgain: () => void
}

export function useTryAgain(readAgain: () => void): TryAgain {
  const [isAsking, setIsAsking] = useState(false)
  const [isReadingAgain, startReadingAgain] = useTransition()

  const tryAgain = async (): Promise<void> => {
    setIsAsking(true)
    const canRead = await isApiAnswering()
    setIsAsking(false)
    if (canRead) {
      startReadingAgain(readAgain)
    }
  }

  return { isTrying: isAsking || isReadingAgain, tryAgain: () => void tryAgain() }
}
