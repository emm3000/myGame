import type { LearnerOverview } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { lessonNumberOf } from '@/learner/lessonNumberOf'
import { CaughtUpCard } from './CaughtUpCard'
import { ReviewsCard } from './ReviewsCard'
import { StudyCard } from './StudyCard'

export function NextStepCard({ learner }: { readonly learner: LearnerOverview }): ReactElement {
  const { chrome, fixedCopy } = usePlayerCopy()
  const { lessons, nextStep } = learner
  const hasStudied = lessons.some(({ isStudied }) => isStudied)
  const title = hasStudied
    ? chrome((catalog) => catalog.todayNextTitle())
    : fixedCopy((catalog) => catalog.todayStartHere())

  switch (nextStep.kind) {
    case 'lessonToStudy': {
      const { lessonId } = nextStep
      return (
        <StudyCard
          key={lessonId}
          title={title}
          lessonId={lessonId}
          lessonNumber={lessonNumberOf(lessonId, lessons)}
        />
      )
    }
    case 'reviews':
      return (
        <ReviewsCard
          title={title}
          dueCount={nextStep.count}
          unreadLessonId={nextStep.readFirst[0]}
        />
      )
    case 'caughtUp':
      return <CaughtUpCard title={title} nextDueAt={learner.nextDueAt} />
  }
}
