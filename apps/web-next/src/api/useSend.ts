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
  const [isSending, startSending] = useTransition()
  const [outcome, setOutcome] = useState<SendOutcome>()
  const isRequestInFlight = useRef(false)

  const readScreenAgain = (): void => startSending(() => router.refresh())
  const goOn = onAccepted ?? readScreenAgain

  const send = (): void => {
    if (isRequestInFlight.current) {
      return
    }
    isRequestInFlight.current = true
    setOutcome(undefined)
    startSending(async () => {
      const answered = await request()
      isRequestInFlight.current = false
      setOutcome(answered)
      if (answered.kind === 'accepted') {
        goOn()
      }
    })
  }

  return { isSending, outcome, send }
}
