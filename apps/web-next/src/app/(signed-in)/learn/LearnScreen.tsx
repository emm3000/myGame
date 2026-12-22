'use client'
import type { LearnerOverview, Placement } from '@mygame/contracts'
import { useSearchParams } from 'next/navigation'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { useStepFocus } from '@/design-system/useStepFocus'
import { lessonNumberOf } from '@/learner/lessonNumberOf'
import { BandLines } from './BandLines'
import { LearnList } from './LearnList'
import { LessonRow } from './LessonRow'
import { PlacementOffer } from './PlacementOffer'
import { ReviewsCard } from './ReviewsCard'
import { ShownLesson } from './ShownLesson'
import { TextRow } from './TextRow'

export interface LearnScreenProps {
  readonly learner: LearnerOverview
  readonly placement: Placement | 'failed'
}

export function LearnScreen({ learner, placement }: LearnScreenProps): ReactElement {
  const { chrome } = usePlayerCopy()
  const pickedId = useSearchParams().get('lesson')
  const shownTitle = useStepFocus(pickedId ?? '')
  const { lessons, texts, bandLines } = learner
  const toStudy = lessons.filter(({ isStudied }) => !isStudied)
  const shown = toStudy.find(({ id }) => id === pickedId) ?? toStudy[0]
  const others = lessons.filter((lesson) => lesson !== shown)
  const isPlacementOpen = placement !== 'failed' && placement.kind !== 'closed'
  return (
    <div className="flex flex-col gap-6">
      {shown !== undefined && (
        <ShownLesson
          key={shown.id}
          lesson={shown}
          number={lessonNumberOf(shown.id, lessons)}
          titleRef={shownTitle.ref}
        />
      )}
      <ReviewsCard learner={learner} />
      {isPlacementOpen && <PlacementOffer isStarted={placement.kind === 'asking'} />}
      {others.length > 0 && (
        <LearnList title={chrome((catalog) => catalog.lessonsLessons())}>
          {others.map((lesson) => (
            <LessonRow
              key={lesson.id}
              lesson={lesson}
              number={lessonNumberOf(lesson.id, lessons)}
            />
          ))}
        </LearnList>
      )}
      {texts.length > 0 && (
        <LearnList title={chrome((catalog) => catalog.lessonsTexts())}>
          {texts.map((text) => (
            <TextRow key={text.id} text={text} />
          ))}
        </LearnList>
      )}
      {bandLines.length > 0 && <BandLines bandLines={bandLines} />}
    </div>
  )
}
