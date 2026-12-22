import { useTransition } from 'react'
import { isApiAnswering } from './isApiAnswering'

export interface TryAgain {
  readonly isTrying: boolean
  readonly tryAgain: () => void
}

export function useTryAgain(readAgain: () => void): TryAgain {
  const [isTrying, startTrying] = useTransition()

  const tryAgain = (): void =>
    startTrying(async () => {
      if (await isApiAnswering()) {
        startTrying(readAgain)
      }
    })

  return { isTrying, tryAgain }
}
