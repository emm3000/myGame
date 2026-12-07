import { type BuildingKind, BuildingKindSchema } from '@mygame/contracts'
import { createFileRoute, Navigate, notFound } from '@tanstack/react-router'
import { Fragment, type ReactElement } from 'react'
import type { ApiClient } from '../../api/apiClient'
import { usePlayerCopy } from '../../copy/usePlayerCopy'
import { LoadingSkeleton, type LoadingSkeletonProps } from '../../design-system/LoadingSkeleton'
import type { LiveTown } from '../../town/liveTown'
import { PlacePage } from '../../town/PlacePage'
import type { Registered } from '../../town/registeredBetween'
import { TownReadFailed } from '../../town/TownReadFailed'
import { useLayoutTown } from '../../town/useLayoutTown'
import type { TownHandle } from '../../town/useTown'
import { useTownHiring } from '../../town/useTownHiring'
import { useTownWork } from '../../town/useTownWork'

const placeSkeletonGroups: LoadingSkeletonProps['groups'] = [['place-card', 'control', 'secondary']]

function LivePlacePage({
  apiClient,
  place,
  town,
  registered,
  handle,
}: {
  readonly apiClient: ApiClient
  readonly place: BuildingKind
  readonly town: LiveTown
  readonly registered: Registered
  readonly handle: TownHandle
}): ReactElement {
  const work = useTownWork(apiClient, handle.adopt, town.overview.readAt)
  const hiring = useTownHiring(apiClient, handle, town.overview.readAt)
  return <PlacePage place={place} town={town} registered={registered} work={work} hiring={hiring} />
}

function PlaceAnswer({
  apiClient,
  place,
  town,
}: {
  readonly apiClient: ApiClient
  readonly place: BuildingKind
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
        <LivePlacePage
          apiClient={apiClient}
          place={place}
          town={town.state.town}
          registered={town.state.registered}
          handle={town}
        />
      )
    default: {
      const unreachable: never = town.state
      return unreachable
    }
  }
}

function PlaceRoute(): ReactElement {
  const { apiClient, building } = Route.useRouteContext()
  const copy = usePlayerCopy()
  const town = useLayoutTown()
  return (
    <LoadingSkeleton
      isLoading={town.state.kind === 'loading'}
      line={copy.chrome((catalog) => catalog.townLoading())}
      groups={placeSkeletonGroups}
      Frame={Fragment}
    >
      <PlaceAnswer apiClient={apiClient} place={building} town={town} />
    </LoadingSkeleton>
  )
}

export const Route = createFileRoute('/_signedIn/town/$building')({
  beforeLoad: ({ params }) => {
    const building = BuildingKindSchema.safeParse(params.building)
    if (!building.success) {
      throw notFound()
    }
    return { building: building.data }
  },
  component: PlaceRoute,
})
