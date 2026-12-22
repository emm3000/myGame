import { useRouter } from 'next/navigation'
import { useRef, useState, useTransition } from 'react'
import type { SendOutcome } from './sendApi'

export interface Send<Value = void> {
  readonly isSending: boolean
  readonly outcome: SendOutcome | undefined
  readonly send: (value: Value) => void
}

export function useSend<Value = void>(
  request: (value: Value) => Promise<SendOutcome>,
  onAccepted?: () => void,
): Send<Value> {
  const router = useRouter()
  const [isWaiting, setIsWaiting] = useState(false)
  const [isReadingAgain, startReadingAgain] = useTransition()
  const [outcome, setOutcome] = useState<SendOutcome>()
  const isRequestInFlight = useRef(false)

  const readScreenAgain = (): void => startReadingAgain(() => router.refresh())
  const goOn = onAccepted ?? readScreenAgain

  const send = async (value: Value): Promise<void> => {
    if (isRequestInFlight.current) {
      return
    }
    isRequestInFlight.current = true
    setIsWaiting(true)
    setOutcome(undefined)
    const answered = await request(value)
    isRequestInFlight.current = false
    setIsWaiting(false)
    setOutcome(answered)
    if (answered.kind === 'accepted') {
      goOn()
    }
  }

  return { isSending: isWaiting || isReadingAgain, outcome, send: (value) => void send(value) }
}
