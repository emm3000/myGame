import type { ReactElement } from 'react'
import { LiveRegion } from '../design-system/LiveRegion'
import type { MicrophoneDenial } from './useMicrophoneDenial'

export function MicrophoneDenialRegion({
  denial: { reason },
}: {
  readonly denial: MicrophoneDenial
}): ReactElement {
  return <LiveRegion labels={reason === undefined ? [] : [reason]} sequence={0} />
}
