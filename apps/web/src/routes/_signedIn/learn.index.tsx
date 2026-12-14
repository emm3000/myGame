import type { LearnerOverview } from '@mygame/contracts'
import { createFileRoute, useNavigate } from '@tanstack/react-router'
import { Fragment, type ReactElement, useCallback } from 'react'
import type { ApiClient } from '../../api/apiClient'
import { usePlayerCopy } from '../../copy/usePlayerCopy'
import { LoadingSkeleton, type LoadingSkeletonProps } from '../../design-system/LoadingSkeleton'
import { LearnerReadFailed } from '../../learner/LearnerReadFailed'
import { useLayoutLearner } from '../../learner/useLayoutLearner'
import type { LearnerHandle, LiveLearner } from '../../learner/useLearner'
import { useLessonStart } from '../../learner/useLessonStart'
import { usePlacementOffer } from '../../placement/usePlacementOffer'
import { SchoolScreen } from '../../school/SchoolScreen'

interface LearnSearch {
  readonly lesson?: string
}

function SchoolPage({
  apiClient,
  learner,
  adopt,
}: {
  readonly apiClient: ApiClient
  readonly learner: LiveLearner
  readonly adopt: LearnerHandle['adopt']
}): ReactElement {
  const navigate = useNavigate()
  const openWords = useCallback(
    (started: LearnerOverview, lessonId: string): void => {
      adopt(started)
      void navigate({ to: '/learn/lessons/$lessonId', params: { lessonId } })
    },
    [adopt, navigate],
  )
  const lessonStart = useLessonStart(apiClient, openWords)
  const placementOffer = usePlacementOffer(apiClient)
  const { lesson } = Route.useSearch()
  return (
    <SchoolScreen
      learner={learner}
      lessonStart={lessonStart}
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
        <SchoolPage apiClient={apiClient} learner={learner.state.learner} adopt={learner.adopt} />
      )
    default: {
      const unreachable: never = learner.state
      return unreachable
    }
  }
}

function SchoolRoute(): ReactElement {
  const { apiClient } = Route.useRouteContext()
  const copy = usePlayerCopy()
  const learner = useLayoutLearner()
  return (
    <LoadingSkeleton
      isLoading={learner.state.kind === 'loading'}
      line={copy.chrome((catalog) => catalog.townLoading())}
      groups={schoolSkeletonGroups}
      Frame={Fragment}
    >
      <SchoolAnswer apiClient={apiClient} learner={learner} />
    </LoadingSkeleton>
  )
}

export const Route = createFileRoute('/_signedIn/learn/')({
  validateSearch: ({ lesson }: Record<string, unknown>): LearnSearch =>
    typeof lesson === 'string' ? { lesson } : {},
  component: SchoolRoute,
})
