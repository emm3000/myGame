import type { Report, TownNewsItem, TownOverview } from '@mygame/contracts'
import { useCallback, useEffect, useRef, useState } from 'react'
import type { ApiClient, ApiOutcome, ApiRefusal } from '../api/apiClient'
import { type ReportClose, useReportClose } from '../report/useReportClose'
import { jobNextInstantOf } from '../town/jobNextInstantOf'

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

export function useUnclosedNews(apiClient: ApiClient, overview: TownOverview): UnclosedNewsHandle {
  const [state, setState] = useState<UnclosedNewsState>({ kind: 'loading' })
  const lastRead = useRef(0)

  const reread = useCallback((): void => {
    lastRead.current += 1
    const sentAs = lastRead.current
    void apiClient.report().then((outcome) => {
      if (sentAs === lastRead.current) {
        setState((held) => stateAfter(held, outcome))
      }
    })
  }, [apiClient])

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

  const dropClosed = useCallback((): void => {
    lastRead.current += 1
    setState({ kind: 'read', items: [] })
  }, [])

  return { state, reread, ...useReportClose(apiClient, dropClosed) }
}
