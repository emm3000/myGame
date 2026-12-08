import { useCallback, useRef, useState } from 'react'
import type { ApiRefusal } from '../api/apiClient'

export type CloseOutcome =
  | { readonly kind: 'closed' }
  | { readonly kind: 'newsCame' }
  | { readonly kind: 'refused'; readonly refusal: ApiRefusal }

export interface ReportClose {
  readonly isClosing: boolean
  readonly closeRefusal: ApiRefusal | undefined
  readonly close: (onClosed: () => void) => void
}

export function useReportClose(closeDrawn: () => Promise<CloseOutcome>): ReportClose {
  const [isClosing, setIsClosing] = useState(false)
  const [closeRefusal, setCloseRefusal] = useState<ApiRefusal | undefined>(undefined)
  const isInFlight = useRef(false)

  const close = useCallback(
    (onClosed: () => void): void => {
      if (isInFlight.current) {
        return
      }
      isInFlight.current = true
      setIsClosing(true)
      setCloseRefusal(undefined)
      void closeDrawn().then((outcome) => {
        isInFlight.current = false
        setIsClosing(false)
        setCloseRefusal(outcome.kind === 'refused' ? outcome.refusal : undefined)
        if (outcome.kind === 'closed') {
          onClosed()
        }
      })
    },
    [closeDrawn],
  )

  return { isClosing, closeRefusal, close }
}
