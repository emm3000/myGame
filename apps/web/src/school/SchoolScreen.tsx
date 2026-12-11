import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { useStepFocus } from '../focus/useStepFocus'
import type { LiveLearner } from '../learner/useLearner'
import type { LessonStart } from '../learner/useLessonStart'
import { PlacementOffer } from '../placement/PlacementOffer'
import type { PlacementOfferState } from '../placement/usePlacementOffer'
import { BandLines } from './BandLines'
import { LessonRows } from './LessonRows'
import { type LessonCardContent, lessonCardOf } from './lessonCardOf'
import { ReviewsRow } from './ReviewsRow'
import { ShownLesson } from './ShownLesson'
import { TextRows } from './TextRows'

export interface SchoolScreenProps {
  readonly learner: LiveLearner
  readonly lessonStart: LessonStart
  readonly placementOffer: PlacementOfferState
  readonly selectedId: string | undefined
}

const shownCardOf = (
  cards: ReadonlyArray<LessonCardContent>,
  selectedId: string | undefined,
): LessonCardContent | undefined => {
  const unstudied = cards.filter(({ isStudied }) => !isStudied)
  return unstudied.find(({ lessonId }) => lessonId === selectedId) ?? unstudied[0]
}

export function SchoolScreen({
  learner,
  lessonStart,
  placementOffer,
  selectedId,
}: SchoolScreenProps): ReactElement {
  const { overview } = learner
  const copy = usePlayerCopy()
  const shownTitle = useStepFocus(selectedId ?? '')
  const cards = overview.lessons.map((lesson) => lessonCardOf(lesson, overview, copy))
  const shown = shownCardOf(cards, selectedId)
  return (
    <div className="flex flex-col gap-6">
      {shown !== undefined && (
        <ShownLesson card={shown} lessonStart={lessonStart} titleRef={shownTitle.ref} />
      )}
      <ReviewsRow learner={learner} />
      <PlacementOffer offer={placementOffer} />
      <LessonRows cards={cards.filter(({ lessonId }) => lessonId !== shown?.lessonId)} />
      <TextRows texts={overview.texts} />
      <BandLines bandLines={overview.bandLines} hasBandStarted={overview.hasBandStarted} />
    </div>
  )
}
