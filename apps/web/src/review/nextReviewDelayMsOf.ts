import type { Reviews } from '@mygame/contracts'
import { longestTimeoutMs } from '../time/longestTimeoutMs'

export function nextReviewDelayMsOf({ due, nextDueAt, readAt }: Reviews): number | undefined {
  if (due.length > 0 || nextDueAt === null) {
    return undefined
  }
  const delayMs = Date.parse(nextDueAt) - Date.parse(readAt)
  return delayMs > 0 ? Math.min(delayMs, longestTimeoutMs) : undefined
}
