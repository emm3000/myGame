import { useRouter } from 'next/navigation'
import { useTransition } from 'react'
import { isApiAnswering } from '@/api/isApiAnswering'
import type { SendOutcome } from '@/api/sendApi'
import { useSend } from '@/api/useSend'

export interface PlacementSend<Sent> {
  readonly isSending: boolean
  readonly isRefused: boolean
  readonly send: (sent: Sent) => void
}

export function usePlacementSend<Sent>(
  request: (sent: Sent) => Promise<SendOutcome>,
): PlacementSend<Sent> {
  const router = useRouter()
  const [isReadingAgain, startReadingAgain] = useTransition()

  const requestThenReadIfRefused = async (sent: Sent): Promise<SendOutcome> => {
    const outcome = await request(sent)
    if (outcome.kind === 'refused' && (await isApiAnswering())) {
      startReadingAgain(() => router.refresh())
    }
    return outcome
  }

  const { isSending, outcome, send } = useSend(requestThenReadIfRefused)
  return {
    isSending: isSending || isReadingAgain,
    isRefused: outcome?.kind === 'refused' && !isReadingAgain,
    send,
  }
}
