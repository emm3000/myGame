import type { LearnerNextStep, TownOverview } from '@mygame/contracts'
import { createFileRoute } from '@tanstack/react-router'
import { Fragment, type ReactElement } from 'react'
import type { ApiClient } from '../../api/apiClient'
import { usePlayerCopy } from '../../copy/usePlayerCopy'
import { LoadingSkeleton, type LoadingSkeletonProps } from '../../design-system/LoadingSkeleton'
import { type LearnerHandle, type LiveLearner, useLearner } from '../../learner/useLearner'
import { type PlacementOfferState, usePlacementOffer } from '../../placement/usePlacementOffer'
import { type SchoolLessons, useSchoolLessons } from '../../school/useSchoolLessons'
import { TodayScreen } from '../../today/TodayScreen'
import { type KeepGoingFramesHandle, useKeepGoingFrames } from '../../today/useKeepGoingFrames'
import { useUnclosedNews } from '../../today/useUnclosedNews'
import { TownReadFailed } from '../../town/TownReadFailed'
import { useBuildStart } from '../../town/useBuildStart'
import { useLayoutTown } from '../../town/useLayoutTown'
import type { TownHandle, TownState } from '../../town/useTown'
import { useTownGuidance } from '../../town/useTownGuidance'

const offersFrames = (step: LearnerNextStep): boolean =>
  step.kind !== 'reviews' && step.text === null

interface LearningParts {
  readonly learner: LiveLearner
  readonly lessons: SchoolLessons
  readonly placementOffer: PlacementOfferState
  readonly keepGoingFrames: KeepGoingFramesHandle
}

function TownTodayPage({
  apiClient,
  town,
  live,
  learning,
}: {
  readonly apiClient: ApiClient
  readonly town: TownHandle
  readonly live: Extract<TownState, { readonly kind: 'live' }>
  readonly learning: LearningParts
}): ReactElement {
  const news = useUnclosedNews(apiClient, live.town.overview)
  const guidance = useTownGuidance(apiClient, live.town.overview, live.readSequence)
  const buildStart = useBuildStart(apiClient, town.adopt, live.town.overview.readAt)
  return (
    <TodayScreen
      {...learning}
      town={{ town: live.town, away: town.away, news, guidance, buildStart }}
    />
  )
}

function TodayPage({
  apiClient,
  town,
  learner,
}: {
  readonly apiClient: ApiClient
  readonly town: TownHandle
  readonly learner: { readonly live: LiveLearner; readonly reread: () => void }
}): ReactElement {
  const adoptAndReread = (overview: TownOverview): void => {
    town.adopt(overview)
    learner.reread()
  }
  const learning: LearningParts = {
    learner: learner.live,
    lessons: useSchoolLessons(apiClient, adoptAndReread, learner.live.overview.readAt),
    placementOffer: usePlacementOffer(apiClient),
    keepGoingFrames: useKeepGoingFrames(
      apiClient,
      town.state.kind === 'live' && offersFrames(learner.live.overview.nextStep),
    ),
  }
  if (town.state.kind === 'live') {
    return <TownTodayPage apiClient={apiClient} town={town} live={town.state} learning={learning} />
  }
  return <TodayScreen {...learning} town={undefined} />
}

const todaySkeletonGroups: LoadingSkeletonProps['groups'] = [['place-card', 'secondary']]

function TodayAnswer({
  apiClient,
  town,
  learner,
}: {
  readonly apiClient: ApiClient
  readonly town: TownHandle
  readonly learner: LearnerHandle
}): ReactElement | null {
  if (learner.state.kind === 'refused') {
    return <TownReadFailed refusal={learner.state.refusal} onRetry={learner.reread} />
  }
  if (town.state.kind === 'refused') {
    return <TownReadFailed refusal={town.state.refusal} onRetry={town.reread} />
  }
  if (learner.state.kind === 'loading' || town.state.kind === 'loading') {
    return null
  }
  return (
    <TodayPage
      apiClient={apiClient}
      town={town}
      learner={{ live: learner.state.learner, reread: learner.reread }}
    />
  )
}

function TodayRoute(): ReactElement {
  const { apiClient } = Route.useRouteContext()
  const copy = usePlayerCopy()
  const town = useLayoutTown()
  const learner = useLearner(apiClient)
  return (
    <LoadingSkeleton
      isLoading={town.state.kind === 'loading' || learner.state.kind === 'loading'}
      line={copy.chrome((catalog) => catalog.townLoading())}
      groups={todaySkeletonGroups}
      Frame={Fragment}
    >
      <TodayAnswer apiClient={apiClient} town={town} learner={learner} />
    </LoadingSkeleton>
  )
}

export const Route = createFileRoute('/_signedIn/')({
  component: TodayRoute,
})
