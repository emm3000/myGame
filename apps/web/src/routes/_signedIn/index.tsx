import type { NextStep } from '@mygame/contracts'
import { createFileRoute } from '@tanstack/react-router'
import { Fragment, type ReactElement } from 'react'
import type { ApiClient } from '../../api/apiClient'
import { SignOutColumn } from '../../auth/SignOutColumn'
import { usePlayerCopy } from '../../copy/usePlayerCopy'
import { LoadingSkeleton, type LoadingSkeletonProps } from '../../design-system/LoadingSkeleton'
import { usePlacementOffer } from '../../placement/usePlacementOffer'
import { useSchoolLessons } from '../../school/useSchoolLessons'
import { TodayScreen } from '../../today/TodayScreen'
import { useKeepGoingFrames } from '../../today/useKeepGoingFrames'
import { useUnclosedNews } from '../../today/useUnclosedNews'
import type { LiveTown } from '../../town/liveTown'
import { NameTownScreen } from '../../town/NameTownScreen'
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

const offersFrames = (step: NextStep): boolean => step.kind === 'caughtUp' && step.text === null

function TodayPage({
  apiClient,
  town,
  away,
  readSequence,
  adopt,
}: {
  readonly apiClient: ApiClient
  readonly town: LiveTown
  readonly away: TownHandle['away']
  readonly readSequence: number
  readonly adopt: TownHandle['adopt']
}): ReactElement {
  const news = useUnclosedNews(apiClient, town.overview)
  const lessons = useSchoolLessons(apiClient, adopt, town.overview.readAt)
  const guidance = useTownGuidance(apiClient, town.overview, readSequence)
  const buildStart = useBuildStart(apiClient, adopt, town.overview.readAt)
  const placementOffer = usePlacementOffer(apiClient)
  const keepGoingFrames = useKeepGoingFrames(apiClient, offersFrames(town.overview.nextStep))
  return (
    <TodayScreen
      town={town}
      away={away}
      news={news}
      lessons={lessons}
      guidance={guidance}
      buildStart={buildStart}
      placementOffer={placementOffer}
      keepGoingFrames={keepGoingFrames}
    />
  )
}

const todaySkeletonGroups: LoadingSkeletonProps['groups'] = [['place-card', 'secondary']]

function TodayAnswer({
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
        <TodayPage
          apiClient={apiClient}
          town={town.state.town}
          away={town.away}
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

function TodayRoute(): ReactElement {
  const { apiClient } = Route.useRouteContext()
  const copy = usePlayerCopy()
  const town = useLayoutTown()
  return (
    <LoadingSkeleton
      isLoading={town.state.kind === 'loading'}
      line={copy.chrome((catalog) => catalog.townLoading())}
      groups={todaySkeletonGroups}
      Frame={Fragment}
    >
      <TodayAnswer apiClient={apiClient} town={town} />
    </LoadingSkeleton>
  )
}

export const Route = createFileRoute('/_signedIn/')({
  component: TodayRoute,
})
