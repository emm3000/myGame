import type { LearnerOverview } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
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
      const lessonNumber = lessons.findIndex(({ id }) => id === lessonId) + 1
      return (
        <StudyCard key={lessonId} title={title} lessonId={lessonId} lessonNumber={lessonNumber} />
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
      return <CaughtUpCard title={title} readAt={learner.readAt} nextDueAt={learner.nextDueAt} />
  }
}
