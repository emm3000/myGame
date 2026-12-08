import type { KeepGoingFrames, KeepGoingWord } from '@mygame/contracts'
import { useCallback, useEffect, useRef, useState } from 'react'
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

  const lastRead = useRef(0)

  const reread = useCallback((): void => {
    lastRead.current += 1
    const sentAs = lastRead.current
    void apiClient.keepGoingFrames().then((outcome) => {
      if (sentAs === lastRead.current) {
        setState((held) => stateAfter(held, outcome))
      }
    })
  }, [apiClient])

  const withdraw = useCallback((): void => {
    lastRead.current += 1
    setState({ kind: 'loading' })
  }, [])

  useEffect(() => {
    if (!isOffered) {
      return
    }
    reread()
    window.addEventListener('focus', reread)
    return () => {
      window.removeEventListener('focus', reread)
      withdraw()
    }
  }, [isOffered, reread, withdraw])

  return { state, reread }
}
