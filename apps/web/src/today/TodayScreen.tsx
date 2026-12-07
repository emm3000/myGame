import type { TownOverview } from '@mygame/contracts'
import type { ReactElement } from 'react'
import type { PlayerCopy } from '../copy/PlayerCopy'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import type { Label } from '../design-system/Label'
import { LabelText } from '../design-system/LabelText'
import { useFocusTarget } from '../focus/useFocusTarget'
import type { PlacementOfferState } from '../placement/usePlacementOffer'
import type { SchoolLessons } from '../school/useSchoolLessons'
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

export interface TodayScreenProps {
  readonly town: LiveTown
  readonly away: TownOverview['away']
  readonly news: UnclosedNewsHandle
  readonly lessons: SchoolLessons
  readonly guidance: Pick<TownGuidance, 'goal' | 'closeGoal'>
  readonly buildStart: BuildStart
  readonly placementOffer: PlacementOfferState
  readonly keepGoingFrames: KeepGoingFramesHandle
}

const hasStudiedALesson = ({ lessons, releasedLessons }: TownOverview): boolean =>
  [...lessons, ...releasedLessons].some(({ isStudied }) => isStudied)

const eyebrowOf = (copy: PlayerCopy, overview: TownOverview): Label =>
  hasStudiedALesson(overview)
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

export function TodayScreen({
  town,
  away,
  news,
  lessons,
  guidance,
  buildStart,
  placementOffer,
  keepGoingFrames,
}: TodayScreenProps): ReactElement {
  const copy = usePlayerCopy()
  const eyebrow = useFocusTarget<HTMLHeadingElement>()
  const card = todayCardOf(copy, town)
  const closeGoal = (): void => {
    guidance.closeGoal()
    eyebrow.focus()
  }
  return (
    <div className="flex flex-col gap-6">
      {card !== undefined && (
        <FirstCard
          card={card}
          eyebrow={eyebrowOf(copy, town.overview)}
          eyebrowRef={eyebrow.ref}
          town={town}
          lessons={lessons}
        />
      )}
      {guidance.goal !== null && <GoalNote goal={guidance.goal} onClose={closeGoal} />}
      <Gained away={away} />
      <UnclosedNews news={news} now={town.at} onClosed={eyebrow.focus} />
      <InProgress town={town} />
      <CanDoNow town={town} buildStart={buildStart} placementOffer={placementOffer} />
      <KeepGoing nextStep={town.overview.nextStep} frames={keepGoingFrames} />
      <Locked town={town} buildStart={buildStart} />
    </div>
  )
}
