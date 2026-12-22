import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { CountdownLine } from '@/design-system/CountdownLine'
import { formatFinish } from '@/time/formatFinish'
import { secondsBetween } from '@/time/secondsBetween'
import { useServerNow } from '@/time/useServerNow'

export function NextReviewLine({ nextDueAt }: { readonly nextDueAt: string }): ReactElement | null {
  const { chrome } = usePlayerCopy()
  const now = useServerNow()
  if (now === undefined) {
    return null
  }
  const secondsLeft = secondsBetween(now.toISOString(), nextDueAt)
  return (
    <CountdownLine
      words={chrome((catalog) => catalog.reviewNextReview())}
      time={chrome((catalog) => formatFinish(catalog, secondsLeft, now))}
      ground="block"
    />
  )
}
