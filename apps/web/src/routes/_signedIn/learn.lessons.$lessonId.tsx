import { createFileRoute, Navigate } from '@tanstack/react-router'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../../copy/usePlayerCopy'
import { LoadingSkeleton, type LoadingSkeletonProps } from '../../design-system/LoadingSkeleton'
import { LessonWordsScreen } from '../../school/LessonWordsScreen'
import { lessonWordsOf } from '../../school/lessonWordsOf'
import { NothingToRead } from '../../school/NothingToRead'
import { SchoolColumnTitled } from '../../school/SchoolColumnTitled'
import { SchoolTitled } from '../../school/SchoolTitled'
import { type LessonReviewsHandle, useLessonReviews } from '../../school/useLessonReviews'
import { useOpenedLessons } from '../../school/useOpenedLessons'
import { useRereadAtLessonFinish } from '../../school/useRereadAtLessonFinish'
import { wayOnOf } from '../../school/wayOnOf'
import type { LiveTown } from '../../town/liveTown'
import { TownReadFailed } from '../../town/TownReadFailed'
import { useLayoutTown } from '../../town/useLayoutTown'
import type { TownHandle } from '../../town/useTown'

function LessonPage({
  town,
  lessonId,
  lessonReviews,
}: {
  readonly town: LiveTown
  readonly lessonId: string
  readonly lessonReviews: LessonReviewsHandle
}): ReactElement | null {
  const opened = useOpenedLessons(lessonId)
  const { state, reread } = lessonReviews
  switch (state.kind) {
    case 'loading':
      return null
    case 'refused':
      return (
        <SchoolTitled>
          <TownReadFailed refusal={state.refusal} onRetry={reread} />
        </SchoolTitled>
      )
    case 'read': {
      const lesson = lessonWordsOf(town, lessonId)
      return lesson === undefined ? (
        <NothingToRead />
      ) : (
        <LessonWordsScreen
          lessonId={lessonId}
          lesson={lesson}
          wayOn={wayOnOf(state.reviews.readFirst, opened)}
        />
      )
    }
    default: {
      const unreachable: never = state
      return unreachable
    }
  }
}

const lessonSkeletonGroups: LoadingSkeletonProps['groups'] = [['control', 'place-card', 'action']]

function LessonAnswer({
  town,
  lessonId,
  lessonReviews,
}: {
  readonly town: TownHandle
  readonly lessonId: string
  readonly lessonReviews: LessonReviewsHandle
}): ReactElement | null {
  switch (town.state.kind) {
    case 'loading':
      return null
    case 'noTown':
      return <Navigate to="/" />
    case 'refused':
      return (
        <SchoolTitled>
          <TownReadFailed refusal={town.state.refusal} onRetry={town.reread} />
        </SchoolTitled>
      )
    case 'live':
      return <LessonPage town={town.state.town} lessonId={lessonId} lessonReviews={lessonReviews} />
    default: {
      const unreachable: never = town.state
      return unreachable
    }
  }
}

function LessonRoute(): ReactElement {
  const { apiClient } = Route.useRouteContext()
  const { lessonId } = Route.useParams()
  const town = useLayoutTown()
  const lessonReviews = useLessonReviews(apiClient)
  useRereadAtLessonFinish(town.state, lessonReviews.reread)
  const isTownLoading = town.state.kind === 'loading'
  const isLessonReviewsLoading =
    town.state.kind === 'live' && lessonReviews.state.kind === 'loading'
  const copy = usePlayerCopy()
  return (
    <LoadingSkeleton
      isLoading={isTownLoading || isLessonReviewsLoading}
      line={copy.chrome((catalog) => catalog.townLoading())}
      groups={lessonSkeletonGroups}
      Frame={SchoolColumnTitled}
    >
      <LessonAnswer town={town} lessonId={lessonId} lessonReviews={lessonReviews} />
    </LoadingSkeleton>
  )
}

export const Route = createFileRoute('/_signedIn/learn/lessons/$lessonId')({
  component: LessonRoute,
})
