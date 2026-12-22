'use client'
import { useRouter } from 'next/navigation'
import { useEffect } from 'react'
import { isApiAnswering } from '@/api/isApiAnswering'
import { longestTimeoutMs } from '@/time/longestTimeoutMs'

export interface KeepFreshProps {
  readonly readAt: string
  readonly nextDueAt: string | null
}

export function KeepFresh({ readAt, nextDueAt }: KeepFreshProps): null {
  const router = useRouter()

  useEffect(() => {
    const readAgain = async (): Promise<void> => {
      if (await isApiAnswering()) {
        router.refresh()
      }
    }

    const msUntilDue = nextDueAt === null ? 0 : Date.parse(nextDueAt) - Date.parse(readAt)
    const timer =
      msUntilDue > 0 ? setTimeout(readAgain, Math.min(msUntilDue, longestTimeoutMs)) : undefined
    window.addEventListener('focus', readAgain)

    return () => {
      clearTimeout(timer)
      window.removeEventListener('focus', readAgain)
    }
  }, [readAt, nextDueAt, router])

  return null
}
