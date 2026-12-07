import type { KeepGoingFrames, KeepGoingWord } from '@mygame/contracts'
import { useCallback, useEffect, useState } from 'react'
import type { ApiClient, ApiOutcome, ApiRefusal } from '../api/apiClient'

export type KeepGoingFramesState =
  | { readonly kind: 'loading' }
  | { readonly kind: 'refused'; readonly refusal: ApiRefusal }
  | { readonly kind: 'read'; readonly words: ReadonlyArray<KeepGoingWord> }

export interface KeepGoingFramesHandle {
  readonly state: KeepGoingFramesState
  readonly reread: () => void
}

const stateAfter = (
  held: KeepGoingFramesState,
  outcome: ApiOutcome<KeepGoingFrames>,
): KeepGoingFramesState => {
  if (outcome.ok) {
    return { kind: 'read', words: outcome.value.words }
  }
  return held.kind === 'read' ? held : { kind: 'refused', refusal: outcome.refusal }
}

export function useKeepGoingFrames(
  apiClient: ApiClient,
  isOffered: boolean,
): KeepGoingFramesHandle {
  const [state, setState] = useState<KeepGoingFramesState>({ kind: 'loading' })

  const reread = useCallback((): void => {
    void apiClient.keepGoingFrames().then((outcome) => {
      setState((held) => stateAfter(held, outcome))
    })
  }, [apiClient])

  useEffect(() => {
    if (!isOffered) {
      return
    }
    reread()
    window.addEventListener('focus', reread)
    return () => window.removeEventListener('focus', reread)
  }, [isOffered, reread])

  return { state, reread }
}
