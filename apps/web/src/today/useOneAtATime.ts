import { useCallback, useRef } from 'react'

export type SendInTurn = <Answer>(send: () => Promise<Answer>) => Promise<Answer>

export function useOneAtATime(): SendInTurn {
  const lastAnswer = useRef<Promise<unknown>>(Promise.resolve())

  return useCallback((send) => {
    const answer = lastAnswer.current.then(send)
    lastAnswer.current = answer
    return answer
  }, [])
}
