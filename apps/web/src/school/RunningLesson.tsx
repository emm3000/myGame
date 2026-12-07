import type { ReactElement } from 'react'
import type { PlayerCopy } from '../copy/PlayerCopy'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { BuildSlot, type BuildSlotState } from '../design-system/BuildSlot'
import { ButtonLink } from '../design-system/ButtonLink'
import { FormAlert } from '../design-system/FormAlert'
import { LabelText } from '../design-system/LabelText'
import { refusalLineOf } from '../refusals/refusalLineOf'
import { finishTimeOf } from '../town/finishTimeOf'
import { lessonNameOf } from '../town/lessonNameOf'
import type { LiveLesson, LiveTown } from '../town/liveTown'
import { lessonLinesOf } from './lessonLinesOf'
import type { SchoolLessons } from './useSchoolLessons'

export interface RunningLessonProps {
  readonly town: LiveTown
  readonly lessons: SchoolLessons
  readonly onStopped: () => void
}

function slotStateOf(
  slot: LiveLesson,
  { town, lessons, onStopped }: RunningLessonProps,
  copy: PlayerCopy,
): BuildSlotState {
  const { chrome } = copy
  const lines = lessonLinesOf(lessonNameOf(slot.lessonId, town.overview), copy)
  const lesson = {
    title: chrome((catalog) => catalog.schoolSlotTitle()),
    buildingName: lines.title,
    levelLabel: undefined,
  }
  if (slot.remainingSeconds <= 0) {
    return {
      kind: 'justFinished',
      message: chrome((catalog) => catalog.schoolSlotDone()),
      ...lesson,
    }
  }
  return {
    kind: 'busy',
    remainingSeconds: slot.remainingSeconds,
    time: finishTimeOf(copy, slot.remainingSeconds, town.at),
    totalSeconds: slot.totalSeconds,
    finishedLabel: chrome((catalog) => catalog.townWorkReady()),
    cancel: {
      label: chrome((catalog) => catalog.schoolSlotStop()),
      accessibleName: lines.stopOf,
      isWaiting: lessons.isStopping,
      workingLine: chrome((catalog) => catalog.shellSending()),
      onCancel: () => lessons.stop(slot.lessonId, onStopped),
    },
    refund: chrome((catalog) => catalog.schoolSlotRefund()),
    ...lesson,
  }
}

export function RunningLesson(props: RunningLessonProps): ReactElement | null {
  const copy = usePlayerCopy()
  const { lessonSlot } = props.town
  const { stopRefused } = props.lessons
  if (lessonSlot === null && stopRefused === undefined) {
    return null
  }
  return (
    <div className="flex flex-col gap-3">
      {lessonSlot !== null && (
        <BuildSlot state={slotStateOf(lessonSlot, props, copy)}>
          <ButtonLink
            to="/learn/lessons/$lessonId"
            params={{ lessonId: lessonSlot.lessonId }}
            tone="door"
          >
            <LabelText label={copy.chrome((catalog) => catalog.schoolLessonReadWords())} />
          </ButtonLink>
        </BuildSlot>
      )}
      {stopRefused !== undefined && (
        <FormAlert
          message={copy.fixedCopy((catalog) =>
            refusalLineOf(catalog, stopRefused.refusal, stopRefused.error),
          )}
        />
      )}
    </div>
  )
}
