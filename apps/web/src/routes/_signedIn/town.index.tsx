import { createFileRoute } from '@tanstack/react-router'
import { Fragment, type ReactElement } from 'react'
import type { ApiClient } from '../../api/apiClient'
import { SignOutColumn } from '../../auth/SignOutColumn'
import { usePlayerCopy } from '../../copy/usePlayerCopy'
import { LoadingSkeleton, type LoadingSkeletonProps } from '../../design-system/LoadingSkeleton'
import type { LiveTown } from '../../town/liveTown'
import { NameTownScreen } from '../../town/NameTownScreen'
import type { Registered } from '../../town/registeredBetween'
import { TownGrid } from '../../town/TownGrid'
import { TownReadFailed } from '../../town/TownReadFailed'
import { useBuildStart } from '../../town/useBuildStart'
import { useFoundTown } from '../../town/useFoundTown'
import { useLayoutTown } from '../../town/useLayoutTown'
import type { TownHandle } from '../../town/useTown'
import { useTownGuidance } from '../../town/useTownGuidance'

function NameTownPage({
  apiClient,
  town,
}: {
  readonly apiClient: ApiClient
  readonly town: TownHandle
}): ReactElement {
  const founding = useFoundTown(apiClient, town.adopt)
  return (
    <NameTownScreen
      name={founding.name}
      isSubmitting={founding.isSubmitting}
      refusal={founding.refusal}
      onNameChange={founding.setName}
      onSubmit={founding.submit}
      onGoToTown={town.reread}
    />
  )
}

function TownGridPage({
  apiClient,
  town,
  registered,
  readSequence,
  adopt,
}: {
  readonly apiClient: ApiClient
  readonly town: LiveTown
  readonly registered: Registered
  readonly readSequence: number
  readonly adopt: TownHandle['adopt']
}): ReactElement {
  const buildStart = useBuildStart(apiClient, adopt, town.overview.readAt)
  const guidance = useTownGuidance(apiClient, town.overview, readSequence)
  return (
    <TownGrid town={town} registered={registered} buildStart={buildStart} guidance={guidance} />
  )
}

const townSkeletonGroups: LoadingSkeletonProps['groups'] = [
  ['place-card'],
  ['place-card', 'place-card', 'place-card'],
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
      return (
        <SignOutColumn apiClient={apiClient}>
          <NameTownPage apiClient={apiClient} town={town} />
        </SignOutColumn>
      )
    case 'refused':
      return <TownReadFailed refusal={town.state.refusal} onRetry={town.reread} />
    case 'live':
      return (
        <TownGridPage
          apiClient={apiClient}
          town={town.state.town}
          registered={town.state.registered}
          readSequence={town.state.readSequence}
          adopt={town.adopt}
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
