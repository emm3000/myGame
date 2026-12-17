import type { LearnerNextStep } from '@mygame/contracts'
import { createFileRoute } from '@tanstack/react-router'
import { Fragment, type ReactElement } from 'react'
import type { ApiClient } from '../../api/apiClient'
import { usePlayerCopy } from '../../copy/usePlayerCopy'
import { LoadingSkeleton, type LoadingSkeletonProps } from '../../design-system/LoadingSkeleton'
import { LearnerReadFailed } from '../../learner/LearnerReadFailed'
import { useLayoutLearner } from '../../learner/useLayoutLearner'
import type { LearnerHandle, LiveLearner } from '../../learner/useLearner'
import { useLessonStart } from '../../learner/useLessonStart'
import { usePlacementOffer } from '../../placement/usePlacementOffer'
import { TodayScreen } from '../../today/TodayScreen'
import { useKeepGoingFrames } from '../../today/useKeepGoingFrames'

const offersFrames = (step: LearnerNextStep): boolean =>
  step.kind !== 'reviews' && step.text === null

function TodayPage({
  apiClient,
  learner,
  adopt,
}: {
  readonly apiClient: ApiClient
  readonly learner: LiveLearner
  readonly adopt: LearnerHandle['adopt']
}): ReactElement {
  const lessonStart = useLessonStart(apiClient, adopt)
  const placementOffer = usePlacementOffer(apiClient)
  const keepGoingFrames = useKeepGoingFrames(apiClient, offersFrames(learner.overview.nextStep))
  return (
    <TodayScreen
      learner={learner}
      lessonStart={lessonStart}
      placementOffer={placementOffer}
      keepGoingFrames={keepGoingFrames}
    />
  )
}

const todaySkeletonGroups: LoadingSkeletonProps['groups'] = [['place-card', 'secondary']]

function TodayAnswer({
  apiClient,
  learner,
}: {
  readonly apiClient: ApiClient
  readonly learner: LearnerHandle
}): ReactElement | null {
  switch (learner.state.kind) {
    case 'loading':
      return null
    case 'refused':
      return <LearnerReadFailed onRetry={learner.reread} />
    case 'read':
      return (
        <TodayPage apiClient={apiClient} learner={learner.state.learner} adopt={learner.adopt} />
      )
    default: {
      const unreachable: never = learner.state
      return unreachable
    }
  }
}

function TodayRoute(): ReactElement {
  const { apiClient } = Route.useRouteContext()
  const copy = usePlayerCopy()
  const learner = useLayoutLearner()
  return (
    <LoadingSkeleton
      isLoading={learner.state.kind === 'loading'}
      line={copy.chrome((catalog) => catalog.lessonsLoading())}
      groups={todaySkeletonGroups}
      Frame={Fragment}
    >
      <TodayAnswer apiClient={apiClient} learner={learner} />
    </LoadingSkeleton>
  )
}

export const Route = createFileRoute('/_signedIn/')({
  component: TodayRoute,
})
