import type { Reviews } from '@mygame/contracts'
import { useCallback, useEffect, useState } from 'react'
import type { ApiClient, ApiRefusal } from '../api/apiClient'
import { nextReviewDelayMsOf } from '../review/nextReviewDelayMsOf'

export type LessonReviewsState =
  | { readonly kind: 'loading' }
  | { readonly kind: 'refused'; readonly refusal: ApiRefusal }
  | { readonly kind: 'read'; readonly reviews: Reviews }

export interface LessonReviewsHandle {
  readonly state: LessonReviewsState
  readonly reread: () => void
}

export function useLessonReviews(apiClient: ApiClient): LessonReviewsHandle {
  const [state, setState] = useState<LessonReviewsState>({ kind: 'loading' })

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
    const delayMs = state.kind === 'read' ? nextReviewDelayMsOf(state.reviews) : undefined
    if (delayMs === undefined) {
      return
    }
    const timer = setTimeout(reread, delayMs)
    return () => clearTimeout(timer)
  }, [state, reread])

  return { state, reread }
}
