import { useRouter } from 'next/navigation'
import { useRef, useState, useTransition } from 'react'
import type { SendOutcome } from './sendApi'

export interface Send {
  readonly isSending: boolean
  readonly outcome: SendOutcome | undefined
  readonly send: () => void
}

export function useSend(request: () => Promise<SendOutcome>, onAccepted?: () => void): Send {
  const router = useRouter()
  const [isWaiting, setIsWaiting] = useState(false)
  const [isReadingAgain, startReadingAgain] = useTransition()
  const [outcome, setOutcome] = useState<SendOutcome>()
  const isRequestInFlight = useRef(false)

  const readScreenAgain = (): void => startReadingAgain(() => router.refresh())
  const goOn = onAccepted ?? readScreenAgain

  const send = async (): Promise<void> => {
    if (isRequestInFlight.current) {
      return
    }
    isRequestInFlight.current = true
    setIsWaiting(true)
    setOutcome(undefined)
    const answered = await request()
    isRequestInFlight.current = false
    setIsWaiting(false)
    setOutcome(answered)
    if (answered.kind === 'accepted') {
      goOn()
    }
  }

  return { isSending: isWaiting || isReadingAgain, outcome, send: () => void send() }
}
