import type { SendOutcome } from '@/api/sendApi'
import { type Send, useSend } from '@/api/useSend'
import type { Address } from '@/design-system/Address'
import { useBrowserRecorder } from '@/voice/useBrowserRecorder'

const openToday = (): void => {
  const address: Address = '/'
  window.location.replace(address)
}

export function useSendThenOpenToday(request: () => Promise<SendOutcome>): Send {
  const recorder = useBrowserRecorder()

  const requestAndDeleteTakes = async (): Promise<SendOutcome> => {
    const outcome = await request()
    const mayHaveOpenedSession =
      outcome.kind === 'accepted' || outcome.refusal.kind === 'Unexpected'
    if (mayHaveOpenedSession) {
      await recorder.deleteTakes()
    }
    return outcome
  }

  const sending = useSend(requestAndDeleteTakes, openToday)
  const isTodayOpening = sending.outcome?.kind === 'accepted'
  return { ...sending, isSending: sending.isSending || isTodayOpening }
}
