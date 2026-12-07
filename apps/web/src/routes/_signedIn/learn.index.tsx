import { createFileRoute, Navigate } from '@tanstack/react-router'
import { Fragment, type ReactElement } from 'react'
import type { ApiClient } from '../../api/apiClient'
import { usePlayerCopy } from '../../copy/usePlayerCopy'
import { LoadingSkeleton, type LoadingSkeletonProps } from '../../design-system/LoadingSkeleton'
import { usePlacementOffer } from '../../placement/usePlacementOffer'
import { SchoolScreen } from '../../school/SchoolScreen'
import { useSchoolLessons } from '../../school/useSchoolLessons'
import type { LiveTown } from '../../town/liveTown'
import { TownReadFailed } from '../../town/TownReadFailed'
import { useLayoutTown } from '../../town/useLayoutTown'
import type { TownHandle } from '../../town/useTown'

interface LearnSearch {
  readonly lesson?: string
}

function SchoolPage({
  apiClient,
  town,
  adopt,
}: {
  readonly apiClient: ApiClient
  readonly town: LiveTown
  readonly adopt: TownHandle['adopt']
}): ReactElement {
  const lessons = useSchoolLessons(apiClient, adopt, town.overview.readAt)
  const placementOffer = usePlacementOffer(apiClient)
  const { lesson } = Route.useSearch()
  return (
    <SchoolScreen
      town={town}
      lessons={lessons}
      placementOffer={placementOffer}
      selectedId={lesson}
    />
  )
}

const schoolSkeletonGroups: LoadingSkeletonProps['groups'] = [
  ['place-card', 'thumbnail', 'action'],
  ['thumbnail', 'thumbnail', 'thumbnail'],
]

function SchoolAnswer({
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
      return <SchoolPage apiClient={apiClient} town={town.state.town} adopt={town.adopt} />
    default: {
      const unreachable: never = town.state
      return unreachable
    }
  }
}

function SchoolRoute(): ReactElement {
  const { apiClient } = Route.useRouteContext()
  const copy = usePlayerCopy()
  const town = useLayoutTown()
  return (
    <LoadingSkeleton
      isLoading={town.state.kind === 'loading'}
      line={copy.chrome((catalog) => catalog.townLoading())}
      groups={schoolSkeletonGroups}
      Frame={Fragment}
    >
      <SchoolAnswer apiClient={apiClient} town={town} />
    </LoadingSkeleton>
  )
}

export const Route = createFileRoute('/_signedIn/learn/')({
  validateSearch: ({ lesson }: Record<string, unknown>): LearnSearch =>
    typeof lesson === 'string' ? { lesson } : {},
  component: SchoolRoute,
})
