import { useRouter } from 'next/navigation'
import { useRef, useState, useTransition } from 'react'
import type { SendOutcome } from './sendApi'

export interface Send<Sent = void> {
  readonly isSending: boolean
  readonly outcome: SendOutcome | undefined
  readonly send: (sent: Sent) => void
}

export function useSend<Sent = void>(
  request: (sent: Sent) => Promise<SendOutcome>,
  onAccepted?: () => void,
): Send<Sent> {
  const router = useRouter()
  const [isWaiting, setIsWaiting] = useState(false)
  const [isReadingAgain, startReadingAgain] = useTransition()
  const [outcome, setOutcome] = useState<SendOutcome>()
  const isRequestInFlight = useRef(false)

  const readScreenAgain = (): void => startReadingAgain(() => router.refresh())
  const goOn = onAccepted ?? readScreenAgain

  const send = async (sent: Sent): Promise<void> => {
    if (isRequestInFlight.current) {
      return
    }
    isRequestInFlight.current = true
    setIsWaiting(true)
    setOutcome(undefined)
    const answered = await request(sent)
    isRequestInFlight.current = false
    setIsWaiting(false)
    setOutcome(answered)
    if (answered.kind === 'accepted') {
      goOn()
    }
  }

  return { isSending: isWaiting || isReadingAgain, outcome, send: (sent) => void send(sent) }
}
