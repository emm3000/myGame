import { useRouter } from 'next/navigation'
import { useRef, useState, useTransition } from 'react'
import type { SendOutcome } from './sendApi'

export interface Send {
  readonly isSending: boolean
  readonly outcome: SendOutcome | undefined
  readonly send: () => void
}

export function useSend(request: () => Promise<SendOutcome>): Send {
  const router = useRouter()
  const [isSending, startSending] = useTransition()
  const [outcome, setOutcome] = useState<SendOutcome>()
  const isWaiting = useRef(false)

  const send = (): void => {
    if (isWaiting.current) {
      return
    }
    isWaiting.current = true
    setOutcome(undefined)
    startSending(async () => {
      const answered = await request()
      isWaiting.current = false
      setOutcome(answered)
      if (answered.kind === 'accepted') {
        startSending(() => router.refresh())
      }
    })
  }

  return { isSending, outcome, send }
}
