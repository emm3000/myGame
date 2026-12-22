import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { LiveRegion } from '@/design-system/LiveRegion'
import type { RetainedRise } from './retainedRiseBetween'

export interface SpokenRiseProps {
  readonly rise: RetainedRise | undefined
  readonly readAt: string
}

export function SpokenRise({ rise, readAt }: SpokenRiseProps): ReactElement {
  const { chrome } = usePlayerCopy()
  const labels = rise === undefined ? [] : [chrome((catalog) => catalog.shellRetainedWords(rise))]
  return <LiveRegion labels={labels} sequence={Date.parse(readAt)} />
}
