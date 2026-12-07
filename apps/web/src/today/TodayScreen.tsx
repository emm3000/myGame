import type { NextStep, NextStepText, TownOverview } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { chromeAroundOf } from '../copy/chromeAroundOf'
import type { PlayerCopy } from '../copy/PlayerCopy'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import { ButtonLink } from '../design-system/ButtonLink'
import type { Label } from '../design-system/Label'
import { LabelText } from '../design-system/LabelText'
import { useFocusTarget } from '../focus/useFocusTarget'
import type { PlacementOfferState } from '../placement/usePlacementOffer'
import type { SchoolLessons } from '../school/useSchoolLessons'
import { goalLinesOf } from '../town/goalLinesOf'
import type { LiveTown } from '../town/liveTown'
import type { TownGoal } from '../town/TownGoal'
import type { TownGuidance } from '../town/useTownGuidance'
import { FirstCard } from './FirstCard'
import { InProgress } from './InProgress'
import { NextLevels } from './NextLevels'
import { todayCardOf } from './todayCardOf'
import type { BuildStart } from './useBuildStart'

export interface TodayScreenProps {
  readonly town: LiveTown
  readonly lessons: SchoolLessons
  readonly guidance: Pick<TownGuidance, 'goal' | 'closeGoal'>
  readonly buildStart: BuildStart
  readonly placementOffer: PlacementOfferState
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

const newestTextOf = (nextStep: NextStep): NextStepText | null =>
  nextStep.kind === 'caughtUp' || nextStep.kind === 'lessonRunning' ? nextStep.text : null

function NewestTextDoor({ text }: { readonly text: NextStepText }): ReactElement {
  const copy = usePlayerCopy()
  return (
    <ButtonLink tone="door" to="/learn/texts/$textId" params={{ textId: text.id }}>
      <LabelText
        label={chromeAroundOf(copy, (catalog, title) => catalog.townNextText({ title }), {
          text: text.title,
          language: 'en',
        })}
      />
    </ButtonLink>
  )
}

export function TodayScreen({
  town,
  lessons,
  guidance,
  buildStart,
  placementOffer,
}: TodayScreenProps): ReactElement {
  const copy = usePlayerCopy()
  const eyebrow = useFocusTarget<HTMLHeadingElement>()
  const card = todayCardOf(copy, town)
  const text = newestTextOf(town.overview.nextStep)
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
      {text !== null && <NewestTextDoor text={text} />}
      <ButtonLink to="/report" tone="door">
        <LabelText label={copy.chrome((catalog) => catalog.shellNavigationReport())} />
      </ButtonLink>
      <InProgress town={town} />
      <NextLevels town={town} buildStart={buildStart} placementOffer={placementOffer} />
    </div>
  )
}
