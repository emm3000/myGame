import { useCallback, useRef, useState } from 'react'
import type { ApiClient, ApiRefusal } from '../api/apiClient'

export interface ReportClose {
  readonly isClosing: boolean
  readonly closeRefusal: ApiRefusal | undefined
  readonly close: (onClosed: () => void) => void
}

export function useReportClose(apiClient: ApiClient, dropClosed: () => void): ReportClose {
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
      void apiClient.closeReport().then((refusal) => {
        isInFlight.current = false
        setIsClosing(false)
        setCloseRefusal(refusal)
        if (refusal === undefined) {
          dropClosed()
          onClosed()
        }
      })
    },
    [apiClient, dropClosed],
  )

  return { isClosing, closeRefusal, close }
}
