import { createFileRoute } from '@tanstack/react-router'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../../copy/usePlayerCopy'
import { LoadingSkeleton, type LoadingSkeletonProps } from '../../design-system/LoadingSkeleton'
import { LearnerReadFailed } from '../../learner/LearnerReadFailed'
import { useLayoutLearner } from '../../learner/useLayoutLearner'
import type { LearnerHandle, LiveLearner } from '../../learner/useLearner'
import { LessonsColumnTitled } from '../../lessons/LessonsColumnTitled'
import { LessonsReadFailed } from '../../lessons/LessonsReadFailed'
import { LessonsTitled } from '../../lessons/LessonsTitled'
import { LessonWordsScreen } from '../../lessons/LessonWordsScreen'
import { lessonWordsOf } from '../../lessons/lessonWordsOf'
import { NothingToRead } from '../../lessons/NothingToRead'
import { type LessonReviewsHandle, useLessonReviews } from '../../lessons/useLessonReviews'
import { useOpenedLessons } from '../../lessons/useOpenedLessons'
import { wayOnOf } from '../../lessons/wayOnOf'

function LessonPage({
  learner,
  lessonId,
  lessonReviews,
}: {
  readonly learner: LiveLearner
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
        <LessonsTitled>
          <LessonsReadFailed refusal={state.refusal} onRetry={reread} />
        </LessonsTitled>
      )
    case 'read': {
      const lesson = lessonWordsOf(learner.overview, lessonId)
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
  learner,
  lessonId,
  lessonReviews,
}: {
  readonly learner: LearnerHandle
  readonly lessonId: string
  readonly lessonReviews: LessonReviewsHandle
}): ReactElement | null {
  switch (learner.state.kind) {
    case 'loading':
      return null
    case 'refused':
      return (
        <LessonsTitled>
          <LearnerReadFailed onRetry={learner.reread} />
        </LessonsTitled>
      )
    case 'read':
      return (
        <LessonPage
          learner={learner.state.learner}
          lessonId={lessonId}
          lessonReviews={lessonReviews}
        />
      )
    default: {
      const unreachable: never = learner.state
      return unreachable
    }
  }
}

function LessonRoute(): ReactElement {
  const { apiClient } = Route.useRouteContext()
  const { lessonId } = Route.useParams()
  const learner = useLayoutLearner()
  const lessonReviews = useLessonReviews(apiClient)
  const isLearnerLoading = learner.state.kind === 'loading'
  const isLessonReviewsLoading =
    learner.state.kind === 'read' && lessonReviews.state.kind === 'loading'
  const copy = usePlayerCopy()
  return (
    <LoadingSkeleton
      isLoading={isLearnerLoading || isLessonReviewsLoading}
      line={copy.chrome((catalog) => catalog.lessonsLoading())}
      groups={lessonSkeletonGroups}
      Frame={LessonsColumnTitled}
    >
      <LessonAnswer learner={learner} lessonId={lessonId} lessonReviews={lessonReviews} />
    </LoadingSkeleton>
  )
}

export const Route = createFileRoute('/_signedIn/learn/lessons/$lessonId')({
  component: LessonRoute,
})
