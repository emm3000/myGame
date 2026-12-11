import type { LearnerOverview } from '@mygame/contracts'
import { useCallback, useEffect, useState } from 'react'
import type { ApiClient, ApiRefusal } from '../api/apiClient'
import { countdownRepaintDelayMsOf } from '../time/countdownRepaintDelayMsOf'
import { elapsedMsSince } from '../time/elapsedMsSince'
import { longestTimeoutMs } from '../time/longestTimeoutMs'
import { secondsBetween } from '../time/secondsBetween'

export interface LiveLearner {
  readonly overview: LearnerOverview
  readonly at: Date
  readonly nextDueSeconds: number | null
}

export type LearnerState =
  | { readonly kind: 'loading' }
  | { readonly kind: 'refused'; readonly refusal: ApiRefusal }
  | { readonly kind: 'read'; readonly learner: LiveLearner }

export interface LearnerHandle {
  readonly state: LearnerState
  readonly reread: () => void
}

interface LastRead {
  readonly overview: LearnerOverview
  readonly receivedAtMs: number
}

const liveLearnerAt = ({ overview, receivedAtMs }: LastRead, nowMs: number): LiveLearner => {
  const at = new Date(Date.parse(overview.readAt) + elapsedMsSince(receivedAtMs, nowMs))
  const { nextDueAt } = overview
  return {
    overview,
    at,
    nextDueSeconds:
      nextDueAt === null ? null : Math.max(0, secondsBetween(at.toISOString(), nextDueAt)),
  }
}

function useRereadAtNextDue(lastRead: LastRead | undefined, reread: () => void): void {
  useEffect(() => {
    const nextDueAt = lastRead?.overview.nextDueAt ?? null
    if (lastRead === undefined || nextDueAt === null) {
      return
    }
    const delayMs = Date.parse(nextDueAt) - Date.parse(lastRead.overview.readAt)
    if (delayMs <= 0) {
      return
    }
    const timer = setTimeout(reread, Math.min(delayMs, longestTimeoutMs))
    return () => clearTimeout(timer)
  }, [lastRead, reread])
}

function useDisplayClock(lastRead: LastRead | undefined): number {
  const [nowMs, setNowMs] = useState(Date.now)
  useEffect(() => {
    if (lastRead === undefined) {
      return
    }
    let repaint: ReturnType<typeof setTimeout>
    const scheduleRepaint = (): void => {
      const { nextDueSeconds } = liveLearnerAt(lastRead, Date.now())
      if (nextDueSeconds === null || nextDueSeconds <= 0) {
        return
      }
      repaint = setTimeout(() => {
        setNowMs(Date.now())
        scheduleRepaint()
      }, countdownRepaintDelayMsOf(nextDueSeconds))
    }
    scheduleRepaint()
    return () => clearTimeout(repaint)
  }, [lastRead])
  return nowMs
}

export function useLearner(apiClient: ApiClient): LearnerHandle {
  const [lastRead, setLastRead] = useState<LastRead>()
  const [refusal, setRefusal] = useState<ApiRefusal>()

  const reread = useCallback((): void => {
    void apiClient.learner().then((outcome) => {
      if (!outcome.ok) {
        setRefusal(outcome.refusal)
        return
      }
      setLastRead({ overview: outcome.value, receivedAtMs: Date.now() })
      setRefusal(undefined)
    })
  }, [apiClient])

  useEffect(() => {
    reread()
  }, [reread])
  useRereadAtNextDue(lastRead, reread)
  const nowMs = useDisplayClock(lastRead)

  if (lastRead !== undefined) {
    return { state: { kind: 'read', learner: liveLearnerAt(lastRead, nowMs) }, reread }
  }
  return {
    state: refusal === undefined ? { kind: 'loading' } : { kind: 'refused', refusal },
    reread,
  }
}
