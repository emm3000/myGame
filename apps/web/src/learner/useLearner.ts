import type { LearnerOverview } from '@mygame/contracts'
import { useCallback, useEffect, useRef, useState } from 'react'
import type { ApiClient, ApiRefusal } from '../api/apiClient'
import { countdownRepaintDelayMsOf } from '../time/countdownRepaintDelayMsOf'
import { elapsedMsSince } from '../time/elapsedMsSince'
import { longestTimeoutMs } from '../time/longestTimeoutMs'
import { secondsBetween } from '../time/secondsBetween'
import { useRereadOnFocus } from '../time/useRereadOnFocus'
import { type RetainedRise, retainedRiseBetween } from './retainedRiseBetween'

export interface LiveLearner {
  readonly overview: LearnerOverview
  readonly at: Date
  readonly nextDueSeconds: number | null
}

export type LearnerState =
  | { readonly kind: 'loading' }
  | { readonly kind: 'refused' }
  | {
      readonly kind: 'read'
      readonly learner: LiveLearner
      readonly retainedRise: RetainedRise | undefined
      readonly readSequence: number
    }

export interface LearnerHandle {
  readonly state: LearnerState
  readonly reread: () => void
  readonly adopt: (overview: LearnerOverview) => void
}

interface LastRead {
  readonly overview: LearnerOverview
  readonly receivedAtMs: number
  readonly retainedRise: RetainedRise | undefined
  readonly readSequence: number
}

interface FailedRead {
  readonly sentAs: number
  readonly refusal: ApiRefusal | 'SignedOut'
}

const retryDelayMs = 60_000

const failureSentAfter = (read: number, failed: FailedRead | undefined): FailedRead | undefined =>
  failed !== undefined && failed.sentAs > read ? failed : undefined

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

function useRetryAfterFailure(failedRead: FailedRead | undefined, reread: () => void): void {
  useEffect(() => {
    if (failedRead === undefined || failedRead.refusal === 'SignedOut') {
      return
    }
    const timer = setTimeout(reread, retryDelayMs)
    return () => clearTimeout(timer)
  }, [failedRead, reread])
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
  const [failedRead, setFailedRead] = useState<FailedRead>()
  const sentReads = useRef(0)
  const adoptedRead = useRef(0)

  const hold = useCallback((overview: LearnerOverview, read: number): void => {
    adoptedRead.current = read
    const receivedAtMs = Date.now()
    setLastRead((held) => ({
      overview,
      receivedAtMs,
      retainedRise: held === undefined ? undefined : retainedRiseBetween(held.overview, overview),
      readSequence: (held?.readSequence ?? 0) + 1,
    }))
    setFailedRead((failed) => failureSentAfter(read, failed))
  }, [])

  const adopt = useCallback(
    (overview: LearnerOverview): void => {
      sentReads.current += 1
      hold(overview, sentReads.current)
    },
    [hold],
  )

  const reread = useCallback((): void => {
    sentReads.current += 1
    const read = sentReads.current
    void apiClient.learner().then((outcome) => {
      if (read < adoptedRead.current) {
        return
      }
      if (!outcome.ok) {
        setFailedRead(
          (failed) => failureSentAfter(read, failed) ?? { sentAs: read, refusal: outcome.refusal },
        )
        return
      }
      hold(outcome.value, read)
    })
  }, [apiClient, hold])

  useEffect(() => {
    reread()
  }, [reread])
  useRereadAtNextDue(lastRead, reread)
  useRetryAfterFailure(failedRead, reread)
  useRereadOnFocus(lastRead?.receivedAtMs, reread)
  const nowMs = useDisplayClock(lastRead)

  if (lastRead !== undefined) {
    const { retainedRise, readSequence } = lastRead
    const learner = liveLearnerAt(lastRead, nowMs)
    return { state: { kind: 'read', learner, retainedRise, readSequence }, reread, adopt }
  }
  return {
    state: failedRead === undefined ? { kind: 'loading' } : { kind: 'refused' },
    reread,
    adopt,
  }
}
