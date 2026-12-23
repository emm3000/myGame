import { useEffect, useRef } from 'react'

export type ReportPlayOffer = (isOffered: boolean) => void

export function usePlayOfferReport(isOffered: boolean, report: ReportPlayOffer | undefined): void {
  const lastReported = useRef(false)
  useEffect(() => {
    if (lastReported.current !== isOffered) {
      lastReported.current = isOffered
      report?.(isOffered)
    }
  }, [isOffered, report])
}
