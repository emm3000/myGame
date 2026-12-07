import type { NextStep } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { useFocusTarget } from '../focus/useFocusTarget'
import { useStepFocus } from '../focus/useStepFocus'
import { PlacementOffer } from '../placement/PlacementOffer'
import type { PlacementOfferState } from '../placement/usePlacementOffer'
import type { LiveTown } from '../town/liveTown'
import { BandLines } from './BandLines'
import { HoldoutCheckRows } from './HoldoutCheckRows'
import { LearningLoad } from './LearningLoad'
import { LessonRows } from './LessonRows'
import { type LessonCardContent, lessonCardOf } from './lessonCardOf'
import { ReviewsRow } from './ReviewsRow'
import { RunningLesson } from './RunningLesson'
import { releasedRowOf } from './releasedRowOf'
import { ShownLesson } from './ShownLesson'
import { SkillList } from './SkillList'
import { TextRows } from './TextRows'
import type { SchoolLessons } from './useSchoolLessons'

export interface SchoolScreenProps {
  readonly town: LiveTown
  readonly lessons: SchoolLessons
  readonly placementOffer: PlacementOfferState
  readonly selectedId: string | undefined
}

const isOpen = ({ state }: LessonCardContent): boolean => state.kind === 'open'

const featuredCardOf = (
  cards: ReadonlyArray<LessonCardContent>,
  selectedId: string | undefined,
): LessonCardContent | undefined => {
  const unstudied = cards.filter(({ state }) => state.kind !== 'studied')
  return (
    unstudied.find(({ lessonId }) => lessonId === selectedId) ??
    unstudied.find(({ state }) => state.kind === 'studying') ??
    unstudied[0]
  )
}

const isAheadOfTheShelf = ({ kind }: NextStep): boolean =>
  kind === 'releasedLesson' || kind === 'holdoutCheck'

export function SchoolScreen({
  town,
  lessons,
  placementOffer,
  selectedId,
}: SchoolScreenProps): ReactElement {
  const { overview } = town
  const copy = usePlayerCopy()
  const { chrome } = copy
  const shownTitle = useStepFocus(selectedId ?? '')
  const learningLine = useFocusTarget<HTMLParagraphElement>()
  const cards = overview.lessons.map((lesson) => lessonCardOf(lesson, town, copy))
  const featured = featuredCardOf(cards, selectedId)
  const isStepAhead = selectedId === undefined && isAheadOfTheShelf(overview.nextStep)
  const shown = isStepAhead ? undefined : featured
  return (
    <div className="flex flex-col gap-6">
      <HoldoutCheckRows checks={overview.dueHoldoutChecks} />
      <RunningLesson town={town} lessons={lessons} onStopped={learningLine.focus} />
      {shown !== undefined && (
        <ShownLesson card={shown} town={town} lessons={lessons} titleRef={shownTitle.ref} />
      )}
      <ReviewsRow town={town} />
      <PlacementOffer offer={placementOffer} />
      <LearningLoad
        town={town}
        nextOpen={featured !== undefined && isOpen(featured) ? featured : cards.find(isOpen)}
        lineRef={learningLine.ref}
      />
      <LessonRows
        cards={cards.filter(({ lessonId }) => lessonId !== shown?.lessonId)}
        releasedCards={overview.releasedLessons.map((lesson) => releasedRowOf(lesson, town, copy))}
        town={town}
        lessons={lessons}
      />
      <TextRows texts={overview.texts} />
      <BandLines bandLines={overview.bandLines} hasBandStarted={overview.hasBandStarted} />
      <SkillList
        skills={overview.skills}
        title={chrome((catalog) => catalog.schoolSkills())}
        empty={chrome((catalog) => catalog.schoolSkillsNone())}
      />
    </div>
  )
}
