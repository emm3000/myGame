import { useCallback, useEffect, useRef } from 'react'

export type SendWhileMounted = <Answer>(send: () => Promise<Answer>) => Promise<Answer>

const neverAnswered = <Answer>(): Promise<Answer> => new Promise(() => undefined)

export function useSendWhileMounted(): SendWhileMounted {
  const isMounted = useRef(false)

  useEffect(() => {
    isMounted.current = true
    return () => {
      isMounted.current = false
    }
  }, [])

  return useCallback((send) => (isMounted.current ? send() : neverAnswered()), [])
}
