import { createFileRoute, Navigate } from '@tanstack/react-router'
import { Fragment, type ReactElement } from 'react'
import type { ApiClient } from '../../api/apiClient'
import { usePlayerCopy } from '../../copy/usePlayerCopy'
import { LoadingSkeleton, type LoadingSkeletonProps } from '../../design-system/LoadingSkeleton'
import { usePlacementOffer } from '../../placement/usePlacementOffer'
import type { LiveTown } from '../../town/liveTown'
import type { Registered } from '../../town/registeredBetween'
import { TownHome } from '../../town/TownHome'
import { TownReadFailed } from '../../town/TownReadFailed'
import { useLayoutTown } from '../../town/useLayoutTown'
import type { TownHandle } from '../../town/useTown'
import { useTownGuidance } from '../../town/useTownGuidance'
import { useTownHiring } from '../../town/useTownHiring'
import { useTownWork } from '../../town/useTownWork'

function TownHomePage({
  apiClient,
  town,
  registered,
  readSequence,
  handle,
}: {
  readonly apiClient: ApiClient
  readonly town: LiveTown
  readonly registered: Registered
  readonly readSequence: number
  readonly handle: TownHandle
}): ReactElement {
  const work = useTownWork(apiClient, handle.adopt, town.overview.readAt)
  const hiring = useTownHiring(apiClient, handle, town.overview.readAt)
  const guidance = useTownGuidance(apiClient, town.overview, readSequence)
  const placementOffer = usePlacementOffer(apiClient)
  return (
    <TownHome
      town={town}
      registered={registered}
      work={work}
      hiring={hiring}
      guidance={guidance}
      placementOffer={placementOffer}
    />
  )
}

const townSkeletonGroups: LoadingSkeletonProps['groups'] = [
  ['place-card', 'thumbnail'],
  ['thumbnail'],
  ['place-card'],
]

function TownAnswer({
  apiClient,
  town,
}: {
  readonly apiClient: ApiClient
  readonly town: TownHandle
}): ReactElement | null {
  switch (town.state.kind) {
    case 'loading':
      return null
    case 'noTown':
      return <Navigate to="/" />
    case 'refused':
      return <TownReadFailed refusal={town.state.refusal} onRetry={town.reread} />
    case 'live':
      return (
        <TownHomePage
          apiClient={apiClient}
          town={town.state.town}
          registered={town.state.registered}
          readSequence={town.state.readSequence}
          handle={town}
        />
      )
    default: {
      const unreachable: never = town.state
      return unreachable
    }
  }
}

function TownPage(): ReactElement {
  const { apiClient } = Route.useRouteContext()
  const copy = usePlayerCopy()
  const town = useLayoutTown()
  return (
    <LoadingSkeleton
      isLoading={town.state.kind === 'loading'}
      line={copy.chrome((catalog) => catalog.townLoading())}
      groups={townSkeletonGroups}
      Frame={Fragment}
    >
      <TownAnswer apiClient={apiClient} town={town} />
    </LoadingSkeleton>
  )
}

export const Route = createFileRoute('/_signedIn/town/')({
  component: TownPage,
})
