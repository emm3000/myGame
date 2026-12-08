import type { Report, TownNewsItem, TownOverview } from '@mygame/contracts'
import { useCallback, useEffect, useRef, useState } from 'react'
import type { ApiClient, ApiOutcome, ApiRefusal } from '../api/apiClient'
import { newsKeyOf } from '../news/newsKeyOf'
import { type CloseOutcome, type ReportClose, useReportClose } from '../report/useReportClose'
import { jobNextInstantOf } from '../town/jobNextInstantOf'
import { useOneAtATime } from './useOneAtATime'
import { useSendWhileMounted } from './useSendWhileMounted'

export type UnclosedNewsState =
  | { readonly kind: 'loading' }
  | { readonly kind: 'refused'; readonly refusal: ApiRefusal }
  | { readonly kind: 'read'; readonly items: ReadonlyArray<TownNewsItem> }

export interface UnclosedNewsHandle extends ReportClose {
  readonly state: UnclosedNewsState
  readonly reread: () => void
}

const stateAfter = (held: UnclosedNewsState, outcome: ApiOutcome<Report>): UnclosedNewsState => {
  if (outcome.ok) {
    return { kind: 'read', items: outcome.value.news }
  }
  return held.kind === 'read' ? held : { kind: 'refused', refusal: outcome.refusal }
}

const runningFinishesOf = ({ work, lessonSlot, hiring, job }: TownOverview): string =>
  [
    work.slot?.finishesAt,
    lessonSlot?.finishesAt,
    hiring.order?.endsAt,
    job === null ? undefined : jobNextInstantOf(job),
  ].join()

const isEveryEventDrawn = (
  served: ReadonlyArray<TownNewsItem>,
  drawn: UnclosedNewsState,
): boolean => {
  const drawnKeys = new Set(drawn.kind === 'read' ? drawn.items.map((item) => newsKeyOf(item)) : [])
  return served.every((item) => drawnKeys.has(newsKeyOf(item)))
}

export function useUnclosedNews(apiClient: ApiClient, overview: TownOverview): UnclosedNewsHandle {
  const [state, setState] = useState<UnclosedNewsState>({ kind: 'loading' })
  const lastRead = useRef<ApiOutcome<Report>>(undefined)
  const sendInTurn = useOneAtATime()
  const sendWhileMounted = useSendWhileMounted()

  const read = useCallback(async (): Promise<ApiOutcome<Report>> => {
    const outcome = await sendWhileMounted(() => apiClient.report())
    lastRead.current = outcome
    setState((held) => stateAfter(held, outcome))
    return outcome
  }, [apiClient, sendWhileMounted])

  const reread = useCallback((): void => {
    void sendInTurn(read)
  }, [sendInTurn, read])

  const runningFinishes = runningFinishesOf(overview)
  const readWith = useRef<string>(undefined)
  useEffect(() => {
    if (readWith.current === runningFinishes) {
      return
    }
    readWith.current = runningFinishes
    reread()
  }, [runningFinishes, reread])

  useEffect(() => {
    window.addEventListener('focus', reread)
    return () => window.removeEventListener('focus', reread)
  }, [reread])

  const closeDrawn = useCallback(
    (): Promise<CloseOutcome> =>
      sendInTurn(async () => {
        const served = lastRead.current?.ok ? lastRead.current : await read()
        if (!served.ok) {
          return { kind: 'refused', refusal: served.refusal }
        }
        if (!isEveryEventDrawn(served.value.news, state)) {
          return { kind: 'newsCame' }
        }
        const refusal = await sendWhileMounted(() => apiClient.closeReport())
        if (refusal !== undefined) {
          return { kind: 'refused', refusal }
        }
        setState({ kind: 'read', items: [] })
        return { kind: 'closed' }
      }),
    [apiClient, sendInTurn, sendWhileMounted, read, state],
  )

  return { state, reread, ...useReportClose(closeDrawn) }
}
