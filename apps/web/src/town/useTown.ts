import type { HireKind, TownOverview } from '@mygame/contracts'
import { useCallback, useEffect, useRef, useState } from 'react'
import type { ApiClient, ApiRefusal } from '../api/apiClient'
import { elapsedMsSince } from '../time/elapsedMsSince'
import { longestTimeoutMs } from '../time/longestTimeoutMs'
import { firstHireEntries, type HireEntries } from './hireCardOf'
import { jobNextInstantOf } from './jobNextInstantOf'
import { type LiveTown, liveTownAt, secondsUntil } from './liveTown'
import { nothingRegistered, type Registered, registeredBetween } from './registeredBetween'
import { townRepaintDelayMsOf } from './townRepaintDelayMsOf'

export type TownState =
  | { readonly kind: 'loading' }
  | { readonly kind: 'noTown' }
  | { readonly kind: 'refused'; readonly refusal: ApiRefusal }
  | {
      readonly kind: 'live'
      readonly town: LiveTown
      readonly registered: Registered
      readonly readSequence: number
    }

export interface TownHandle {
  readonly state: TownState
  readonly away: TownOverview['away']
  readonly forgetAway: () => void
  readonly adopt: (overview: TownOverview) => void
  readonly reread: () => void
  readonly hireEntries: HireEntries
  readonly enterHire: (hire: HireKind, entry: string) => void
}

interface LastRead {
  readonly overview: TownOverview
  readonly receivedAtMs: number
  readonly registered: Registered
  readonly readSequence: number
}

const rereadIntervalMs = 60_000
const focusFloorMs = 1000

const elapsedSecondsSince = (receivedAtMs: number, nowMs: number): number =>
  elapsedMsSince(receivedAtMs, nowMs) / 1000

const slotFinishSecondsOf = (overview: TownOverview): number =>
  overview.work.slot === null ? 0 : secondsUntil(overview.work.slot.finishesAt, overview, 0)

const lessonFinishSecondsOf = (overview: TownOverview): number =>
  overview.lessonSlot === null ? 0 : secondsUntil(overview.lessonSlot.finishesAt, overview, 0)

const hiringEndSecondsOf = (overview: TownOverview): number =>
  overview.hiring.order === null ? 0 : secondsUntil(overview.hiring.order.endsAt, overview, 0)

const jobNextSecondsOf = (overview: TownOverview): number =>
  overview.job === null ? 0 : secondsUntil(jobNextInstantOf(overview.job), overview, 0)

const nextDueSecondsOf = (overview: TownOverview): number =>
  overview.nextDueAt === null ? 0 : secondsUntil(overview.nextDueAt, overview, 0)

const seasonEndSecondsOf = (overview: TownOverview): number =>
  overview.season === null ? 0 : secondsUntil(overview.season.endsAt, overview, 0)

function useRereadPolicy(lastRead: LastRead | undefined, read: () => void): void {
  useEffect(() => {
    const readOnFocus = (): void => {
      if (lastRead !== undefined && Date.now() - lastRead.receivedAtMs < focusFloorMs) {
        return
      }
      read()
    }
    window.addEventListener('focus', readOnFocus)
    return () => window.removeEventListener('focus', readOnFocus)
  }, [lastRead, read])

  useEffect(() => {
    if (lastRead === undefined) {
      return
    }
    const timers = [setTimeout(read, rereadIntervalMs)]
    const finishSeconds = [
      slotFinishSecondsOf(lastRead.overview),
      lessonFinishSecondsOf(lastRead.overview),
      hiringEndSecondsOf(lastRead.overview),
      jobNextSecondsOf(lastRead.overview),
      nextDueSecondsOf(lastRead.overview),
      seasonEndSecondsOf(lastRead.overview),
    ]
    for (const seconds of finishSeconds.filter((seconds) => seconds > 0)) {
      timers.push(setTimeout(read, Math.min(seconds * 1000, longestTimeoutMs)))
    }
    return () => {
      for (const timer of timers) {
        clearTimeout(timer)
      }
    }
  }, [lastRead, read])
}

function useDisplayClock(lastRead: LastRead | undefined, hireEntries: HireEntries): number {
  const [nowMs, setNowMs] = useState(Date.now)
  const paintedAtMs = useRef(nowMs)
  useEffect(() => {
    if (lastRead === undefined) {
      return
    }
    let repaint: ReturnType<typeof setTimeout>
    const scheduleRepaint = (fromMs: number): void => {
      const elapsedSeconds = elapsedSecondsSince(lastRead.receivedAtMs, fromMs)
      const delayMs = townRepaintDelayMsOf(
        liveTownAt(lastRead.overview, elapsedSeconds),
        hireEntries,
      )
      repaint = setTimeout(
        () => {
          paintedAtMs.current = Date.now()
          setNowMs(paintedAtMs.current)
          scheduleRepaint(paintedAtMs.current)
        },
        Math.max(0, fromMs + delayMs - Date.now()),
      )
    }
    scheduleRepaint(Math.max(paintedAtMs.current, lastRead.receivedAtMs))
    return () => clearTimeout(repaint)
  }, [lastRead, hireEntries])
  return nowMs
}

export function useTown(apiClient: ApiClient): TownHandle {
  const [lastRead, setLastRead] = useState<LastRead>()
  const [refusal, setRefusal] = useState<ApiRefusal>()
  const [away, setAway] = useState<TownOverview['away']>(null)
  const [hireEntries, setHireEntries] = useState(firstHireEntries)
  const isReading = useRef(false)

  const adopt = useCallback((overview: TownOverview): void => {
    const receivedAtMs = Date.now()
    setLastRead((held) => ({
      overview,
      receivedAtMs,
      registered:
        held === undefined ? nothingRegistered : registeredBetween(held.overview, overview),
      readSequence: (held?.readSequence ?? 0) + 1,
    }))
    setAway((held) => overview.away ?? held)
    setRefusal(undefined)
  }, [])

  const read = useCallback(async (): Promise<void> => {
    if (isReading.current) {
      return
    }
    isReading.current = true
    const outcome = await apiClient.town()
    isReading.current = false
    if (outcome.ok) {
      adopt(outcome.value)
      return
    }
    setRefusal(outcome.refusal)
  }, [apiClient, adopt])

  useEffect(() => {
    void read()
  }, [read])
  useRereadPolicy(lastRead, read)
  const nowMs = useDisplayClock(lastRead, hireEntries)
  const reread = useCallback((): void => {
    void read()
  }, [read])
  const enterHire = useCallback((hire: HireKind, entry: string): void => {
    setHireEntries((held) => ({ ...held, [hire]: entry }))
  }, [])
  const forgetAway = useCallback((): void => setAway(null), [])
  const handle = { away, forgetAway, adopt, reread, hireEntries, enterHire }

  if (refusal === 'TownNotFound') {
    return { state: { kind: 'noTown' }, ...handle }
  }
  if (lastRead !== undefined) {
    const elapsedSeconds = elapsedSecondsSince(lastRead.receivedAtMs, nowMs)
    return {
      state: {
        kind: 'live',
        town: liveTownAt(lastRead.overview, elapsedSeconds),
        registered: lastRead.registered,
        readSequence: lastRead.readSequence,
      },
      ...handle,
    }
  }
  return {
    state: refusal === undefined ? { kind: 'loading' } : { kind: 'refused', refusal },
    ...handle,
  }
}
