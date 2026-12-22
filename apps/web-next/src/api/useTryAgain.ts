import { useTransition } from 'react'
import { isApiAnswering } from './isApiAnswering'

export interface TryAgain {
  readonly isTrying: boolean
  readonly tryAgain: () => void
}

export function useTryAgain(readAgain: () => void): TryAgain {
  const [isTrying, startTrying] = useTransition()

  const readWhileTrying = (): void => startTrying(readAgain)

  const tryAgain = (): void =>
    startTrying(async () => {
      if (await isApiAnswering()) {
        readWhileTrying()
      }
    })

  return { isTrying, tryAgain }
}
