'use client'
import { useRouter } from 'next/navigation'
import { useEffect } from 'react'
import { isApiAnswering } from '@/api/isApiAnswering'
import { elapsedMsSince } from '@/time/elapsedMsSince'
import { longestTimeoutMs } from '@/time/longestTimeoutMs'

const shortestMsBetweenReads = 1000

export interface KeepFreshProps {
  readonly readAt: string
  readonly nextDueAt: string | null
}

export function KeepFresh({ readAt, nextDueAt }: KeepFreshProps): null {
  const router = useRouter()

  useEffect(() => {
    const receivedAtMs = Date.now()

    const readAgain = async (): Promise<void> => {
      if (await isApiAnswering()) {
        router.refresh()
      }
    }

    const readAgainOnFocus = (): void => {
      if (elapsedMsSince(receivedAtMs, Date.now()) >= shortestMsBetweenReads) {
        void readAgain()
      }
    }

    const msUntilDue = nextDueAt === null ? 0 : Date.parse(nextDueAt) - Date.parse(readAt)
    const timer =
      msUntilDue > 0 ? setTimeout(readAgain, Math.min(msUntilDue, longestTimeoutMs)) : undefined
    window.addEventListener('focus', readAgainOnFocus)

    return () => {
      clearTimeout(timer)
      window.removeEventListener('focus', readAgainOnFocus)
    }
  }, [readAt, nextDueAt, router])

  return null
}
