import { useRouter } from 'next/navigation'
import { useTransition } from 'react'
import { isApiAnswering } from '@/api/isApiAnswering'
import type { SendOutcome } from '@/api/sendApi'
import { useSend } from '@/api/useSend'

export interface PlacementSend<Value> {
  readonly isSending: boolean
  readonly isRefused: boolean
  readonly send: (value: Value) => void
}

export function usePlacementSend<Value>(
  request: (value: Value) => Promise<SendOutcome>,
): PlacementSend<Value> {
  const router = useRouter()
  const [isReadingAfterRefusal, startReadingAfterRefusal] = useTransition()

  const requestThenReadIfRefused = async (value: Value): Promise<SendOutcome> => {
    const outcome = await request(value)
    if (outcome.kind === 'refused' && (await isApiAnswering())) {
      startReadingAfterRefusal(() => router.refresh())
    }
    return outcome
  }

  const { isSending, outcome, send } = useSend(requestThenReadIfRefused)
  return {
    isSending: isSending || isReadingAfterRefusal,
    isRefused: outcome?.kind === 'refused' && !isReadingAfterRefusal,
    send,
  }
}
