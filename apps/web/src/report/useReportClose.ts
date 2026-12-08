import type { Report } from '@mygame/contracts'
import { useCallback, useRef, useState } from 'react'
import type { ApiClient, ApiRefusal } from '../api/apiClient'

export interface ReportClose {
  readonly isClosing: boolean
  readonly closeRefusal: ApiRefusal | undefined
  readonly closedUpTo: Report['readAt'] | undefined
  readonly close: (readAt: Report['readAt'], onClosed: () => void) => void
}

export function useReportClose(apiClient: ApiClient): ReportClose {
  const [isClosing, setIsClosing] = useState(false)
  const [closeRefusal, setCloseRefusal] = useState<ApiRefusal | undefined>(undefined)
  const [closedUpTo, setClosedUpTo] = useState<Report['readAt'] | undefined>(undefined)
  const isInFlight = useRef(false)

  const close = useCallback(
    (readAt: Report['readAt'], onClosed: () => void): void => {
      if (isInFlight.current) {
        return
      }
      isInFlight.current = true
      setIsClosing(true)
      setCloseRefusal(undefined)
      void apiClient.closeReport(readAt).then((refusal) => {
        isInFlight.current = false
        setIsClosing(false)
        setCloseRefusal(refusal)
        if (refusal === undefined) {
          setClosedUpTo(readAt)
          onClosed()
        }
      })
    },
    [apiClient],
  )

  return { isClosing, closeRefusal, closedUpTo, close }
}
