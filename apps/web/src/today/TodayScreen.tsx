import type { TownOverview } from '@mygame/contracts'
import type { ReactElement } from 'react'
import type { PlayerCopy } from '../copy/PlayerCopy'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import type { Label } from '../design-system/Label'
import { LabelText } from '../design-system/LabelText'
import { useFocusTarget } from '../focus/useFocusTarget'
import type { LiveLearner } from '../learner/useLearner'
import type { LessonStart } from '../learner/useLessonStart'
import type { PlacementOfferState } from '../placement/usePlacementOffer'
import { goalLinesOf } from '../town/goalLinesOf'
import type { LiveTown } from '../town/liveTown'
import type { TownGoal } from '../town/TownGoal'
import type { BuildStart } from '../town/useBuildStart'
import type { TownGuidance } from '../town/useTownGuidance'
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
  readonly guidance: Pick<TownGuidance, 'goal' | 'closeGoal'>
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

function GoalNote({
  goal,
  onClose,
}: {
  readonly goal: TownGoal
  readonly onClose: () => void
}): ReactElement {
  const copy = usePlayerCopy()
  const { line, states } = goalLinesOf(copy, goal)
  return (
    <div className="flex flex-col items-start gap-1 text-ink">
      {[line, ...states].map((label) => (
        <p key={label.text} className="m-0 text-body">
          <LabelText label={label} />
        </p>
      ))}
      <Button type="button" tone="link" onClick={onClose}>
        <LabelText label={copy.chrome((catalog) => catalog.townGoalClose())} />
      </Button>
    </div>
  )
}

function TownUpdates({
  town: { town, away, news, guidance },
  onClosed,
}: {
  readonly town: TodayTown
  readonly onClosed: () => void
}): ReactElement {
  const closeGoal = (): void => {
    guidance.closeGoal()
    onClosed()
  }
  return (
    <>
      {guidance.goal !== null && <GoalNote goal={guidance.goal} onClose={closeGoal} />}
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
