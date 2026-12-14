import type { TownOverview } from '@mygame/contracts'
import type { ReactElement } from 'react'
import type { PlayerCopy } from '../copy/PlayerCopy'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import type { Label } from '../design-system/Label'
import { useFocusTarget } from '../focus/useFocusTarget'
import type { LiveLearner } from '../learner/useLearner'
import type { LessonStart } from '../learner/useLessonStart'
import type { PlacementOfferState } from '../placement/usePlacementOffer'
import type { LiveTown } from '../town/liveTown'
import type { BuildStart } from '../town/useBuildStart'
import { CanDoNow } from './CanDoNow'
import { FirstCard } from './FirstCard'
import { Gained } from './Gained'
import { InProgress } from './InProgress'
import { KeepGoing } from './KeepGoing'
import { Locked } from './Locked'
import { todayCardOf } from './todayCardOf'
import { UnclosedNews } from './UnclosedNews'
import type { KeepGoingFramesHandle } from './useKeepGoingFrames'
import type { UnclosedNewsHandle } from './useUnclosedNews'

export interface TodayTown {
  readonly town: LiveTown
  readonly away: TownOverview['away']
  readonly news: UnclosedNewsHandle
  readonly buildStart: BuildStart
}

export interface TodayScreenProps {
  readonly learner: LiveLearner
  readonly town: TodayTown | undefined
  readonly lessonStart: LessonStart
  readonly placementOffer: PlacementOfferState
  readonly keepGoingFrames: KeepGoingFramesHandle
}

const eyebrowOf = (copy: PlayerCopy, { overview }: LiveLearner): Label =>
  overview.lessons.some(({ isStudied }) => isStudied)
    ? copy.chrome((catalog) => catalog.townNextTitle())
    : copy.fixedCopy((catalog) => catalog.todayStartHere())

function TownUpdates({
  town: { town, away, news },
  onClosed,
}: {
  readonly town: TodayTown
  readonly onClosed: () => void
}): ReactElement {
  return (
    <>
      <Gained away={away} />
      <UnclosedNews news={news} now={town.at} onClosed={onClosed} />
      <InProgress town={town} />
    </>
  )
}

export function TodayScreen({
  learner,
  town,
  lessonStart,
  placementOffer,
  keepGoingFrames,
}: TodayScreenProps): ReactElement {
  const copy = usePlayerCopy()
  const eyebrow = useFocusTarget<HTMLHeadingElement>()
  return (
    <div className="flex flex-col gap-6">
      <FirstCard
        card={todayCardOf(copy, learner)}
        eyebrow={eyebrowOf(copy, learner)}
        eyebrowRef={eyebrow.ref}
        lessonStart={lessonStart}
      />
      {town !== undefined && <TownUpdates town={town} onClosed={eyebrow.focus} />}
      <CanDoNow
        builds={town && { town: town.town, buildStart: town.buildStart }}
        placementOffer={placementOffer}
      />
      <KeepGoing nextStep={learner.overview.nextStep} frames={keepGoingFrames} />
      {town !== undefined && <Locked town={town.town} buildStart={town.buildStart} />}
    </div>
  )
}
