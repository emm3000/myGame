import { useState } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import type { Label } from '../design-system/Label'

export interface MicrophoneDenial {
  readonly reason: Label | undefined
  readonly deny: () => void
}

export function useMicrophoneDenial(): MicrophoneDenial {
  const [isDenied, setDenied] = useState(false)
  const { fixedCopy } = usePlayerCopy()
  return {
    reason: isDenied ? fixedCopy((catalog) => catalog.lessonsLessonWordRecordDenied()) : undefined,
    deny: () => setDenied(true),
  }
}
