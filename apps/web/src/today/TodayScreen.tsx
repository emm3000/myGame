import type { ReactElement } from 'react'
import type { PlayerCopy } from '../copy/PlayerCopy'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import type { Label } from '../design-system/Label'
import type { LiveLearner } from '../learner/useLearner'
import type { LessonStart } from '../learner/useLessonStart'
import type { PlacementOfferState } from '../placement/usePlacementOffer'
import { CanDoNow } from './CanDoNow'
import { FirstCard } from './FirstCard'
import { KeepGoing } from './KeepGoing'
import { todayCardOf } from './todayCardOf'
import type { KeepGoingFramesHandle } from './useKeepGoingFrames'

export interface TodayScreenProps {
  readonly learner: LiveLearner
  readonly lessonStart: LessonStart
  readonly placementOffer: PlacementOfferState
  readonly keepGoingFrames: KeepGoingFramesHandle
}

const eyebrowOf = (copy: PlayerCopy, { overview }: LiveLearner): Label =>
  overview.lessons.some(({ isStudied }) => isStudied)
    ? copy.chrome((catalog) => catalog.todayNextTitle())
    : copy.fixedCopy((catalog) => catalog.todayStartHere())

export function TodayScreen({
  learner,
  lessonStart,
  placementOffer,
  keepGoingFrames,
}: TodayScreenProps): ReactElement {
  const copy = usePlayerCopy()
  return (
    <div className="flex flex-col gap-6">
      <FirstCard
        card={todayCardOf(copy, learner)}
        eyebrow={eyebrowOf(copy, learner)}
        lessonStart={lessonStart}
      />
      <CanDoNow placementOffer={placementOffer} />
      <KeepGoing nextStep={learner.overview.nextStep} frames={keepGoingFrames} />
    </div>
  )
}
