import type { TipKind, TownOverview } from '@mygame/contracts'
import { useCallback, useEffect, useRef, useState } from 'react'
import type { ApiClient } from '../api/apiClient'

export interface TownGuidance {
  readonly tip: TipKind | null
  readonly closeTip: (tip: TipKind) => void
}

function useTipCloses(apiClient: ApiClient, readSequence: number): (tip: TipKind) => Promise<void> {
  const unsent = useRef(new Set<TipKind>())

  const send = useCallback(
    async (tip: TipKind): Promise<void> => {
      unsent.current.delete(tip)
      const refusal = await apiClient.markTipSeen(tip)
      if (refusal !== undefined) {
        unsent.current.add(tip)
      }
    },
    [apiClient],
  )

  const resentAtRead = useRef(readSequence)
  useEffect(() => {
    if (resentAtRead.current === readSequence) {
      return
    }
    resentAtRead.current = readSequence
    for (const tip of [...unsent.current]) {
      void send(tip)
    }
  }, [readSequence, send])

  return send
}

export function useTownGuidance(
  apiClient: ApiClient,
  { tip }: TownOverview,
  readSequence: number,
): TownGuidance {
  const closedTips = useRef(new Set<TipKind>())
  const [closed, setClosed] = useState<ReadonlySet<TipKind>>(new Set())
  const send = useTipCloses(apiClient, readSequence)

  const closeTip = useCallback(
    (shown: TipKind): void => {
      if (closedTips.current.has(shown)) {
        return
      }
      closedTips.current.add(shown)
      setClosed(new Set(closedTips.current))
      void send(shown)
    },
    [send],
  )

  return { tip: tip === null || closed.has(tip) ? null : tip, closeTip }
}
