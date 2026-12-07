import type { Reviews } from '@mygame/contracts'
import { useCallback, useEffect, useState } from 'react'
import type { ApiClient, ApiRefusal } from '../api/apiClient'
import { longestTimeoutMs } from '../time/longestTimeoutMs'

export type ReadFirstState =
  | { readonly kind: 'loading' }
  | { readonly kind: 'refused'; readonly refusal: ApiRefusal }
  | { readonly kind: 'read'; readonly reviews: Reviews }

export interface ReadFirstHandle {
  readonly state: ReadFirstState
  readonly reread: () => void
}

function nextReviewDelayMsOf(state: ReadFirstState): number | undefined {
  if (state.kind !== 'read' || state.reviews.due.length > 0 || state.reviews.nextDueAt === null) {
    return undefined
  }
  const delayMs = Date.parse(state.reviews.nextDueAt) - Date.parse(state.reviews.readAt)
  return delayMs > 0 ? Math.min(delayMs, longestTimeoutMs) : undefined
}

export function useReadFirst(apiClient: ApiClient): ReadFirstHandle {
  const [state, setState] = useState<ReadFirstState>({ kind: 'loading' })

  const reread = useCallback((): void => {
    void apiClient.reviews().then((outcome) => {
      setState(
        outcome.ok
          ? { kind: 'read', reviews: outcome.value }
          : { kind: 'refused', refusal: outcome.refusal },
      )
    })
  }, [apiClient])

  useEffect(() => {
    reread()
  }, [reread])

  useEffect(() => {
    const delayMs = nextReviewDelayMsOf(state)
    if (delayMs === undefined) {
      return
    }
    const timer = setTimeout(reread, delayMs)
    return () => clearTimeout(timer)
  }, [state, reread])

  return { state, reread }
}
