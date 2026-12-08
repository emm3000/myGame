import type { Report, TownNewsItem, TownOverview } from '@mygame/contracts'
import { useCallback, useEffect, useRef, useState } from 'react'
import type { ApiClient, ApiOutcome, ApiRefusal } from '../api/apiClient'
import { type ReportClose, useReportClose } from '../report/useReportClose'
import { jobNextInstantOf } from '../town/jobNextInstantOf'

export type UnclosedNewsState =
  | { readonly kind: 'loading' }
  | { readonly kind: 'refused'; readonly refusal: ApiRefusal }
  | {
      readonly kind: 'read'
      readonly items: ReadonlyArray<TownNewsItem>
      readonly readAt: Report['readAt']
    }

export interface UnclosedNewsHandle extends ReportClose {
  readonly state: UnclosedNewsState
  readonly reread: () => void
}

const isAfter = (instant: string, other: string): boolean => Date.parse(instant) > Date.parse(other)

const stateAfter = (held: UnclosedNewsState, outcome: ApiOutcome<Report>): UnclosedNewsState => {
  if (!outcome.ok) {
    return held.kind === 'read' ? held : { kind: 'refused', refusal: outcome.refusal }
  }
  const { news: items, readAt } = outcome.value
  return held.kind === 'read' && isAfter(held.readAt, readAt)
    ? held
    : { kind: 'read', items, readAt }
}

const runningFinishesOf = ({ work, lessonSlot, hiring, job }: TownOverview): string =>
  [
    work.slot?.finishesAt,
    lessonSlot?.finishesAt,
    hiring.order?.endsAt,
    job === null ? undefined : jobNextInstantOf(job),
  ].join()

const unclosedStateOf = (
  held: UnclosedNewsState,
  closedUpTo: Report['readAt'] | undefined,
): UnclosedNewsState =>
  held.kind === 'read' && closedUpTo !== undefined
    ? { ...held, items: held.items.filter(({ occurredAt }) => isAfter(occurredAt, closedUpTo)) }
    : held

export function useUnclosedNews(apiClient: ApiClient, overview: TownOverview): UnclosedNewsHandle {
  const [held, setHeld] = useState<UnclosedNewsState>({ kind: 'loading' })
  const reportClose = useReportClose(apiClient)

  const reread = useCallback((): void => {
    void apiClient.report().then((outcome) => setHeld((drawn) => stateAfter(drawn, outcome)))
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

  return { state: unclosedStateOf(held, reportClose.closedUpTo), reread, ...reportClose }
}
