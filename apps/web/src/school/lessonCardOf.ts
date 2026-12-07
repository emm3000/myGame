import type { TownOverview } from '@mygame/contracts'
import type { WordStanding } from '@mygame/domain'
import type { PlayerCopy } from '../copy/PlayerCopy'
import type { CardActionState } from '../design-system/CardAction'
import { formatDuration } from '../design-system/formatDuration'
import type { Label } from '../design-system/Label'
import { townResourceNameOf } from '../resources/townResourceNameOf'
import { lessonNumberOf } from '../town/lessonNameOf'
import type { LiveTown } from '../town/liveTown'
import { slotBusyLineOf } from './slotBusyLineOf'

type Lesson = TownOverview['lessons'][number]

type StudyableLesson = Pick<
  Lesson,
  'id' | 'isStudied' | 'requiredSchoolLevel' | 'words' | 'enteringWordCount'
>

export type LessonCardState =
  | { readonly kind: 'studied' }
  | { readonly kind: 'studying' }
  | { readonly kind: 'open'; readonly action: CardActionState }

export interface LessonCardContent {
  readonly lessonId: string
  readonly title: Label
  readonly theme: string
  readonly detailLine: Label
  readonly studyLabel: Label
  readonly standings: ReadonlyArray<WordStanding>
  readonly enteringWordCount: number
  readonly state: LessonCardState
}

export const isPastLearningCap = (
  lesson: Pick<Lesson, 'enteringWordCount'>,
  { learning }: TownOverview,
): boolean => learning.inLearning + lesson.enteringWordCount > learning.cap

function actionOf(lesson: StudyableLesson, town: LiveTown, copy: PlayerCopy): CardActionState {
  const { learning, buildings } = town.overview
  if (town.lessonSlot !== null) {
    return { kind: 'blocked', reason: slotBusyLineOf(town.lessonSlot, town, copy) }
  }
  if (buildings.school.level < lesson.requiredSchoolLevel) {
    return {
      kind: 'blocked',
      reason: copy.chrome((catalog) =>
        catalog.schoolLessonNeedsSchool({ level: lesson.requiredSchoolLevel }),
      ),
    }
  }
  if (isPastLearningCap(lesson, town.overview)) {
    return {
      kind: 'blocked',
      reason: copy.chrome((catalog) =>
        catalog.schoolLessonCapReached({
          inLearning: learning.inLearning,
          cap: learning.cap,
          count: lesson.enteringWordCount,
        }),
      ),
    }
  }
  return { kind: 'affordable' }
}

export function lessonStateOf(
  lesson: StudyableLesson,
  town: LiveTown,
  copy: PlayerCopy,
): LessonCardState {
  if (lesson.isStudied) {
    return { kind: 'studied' }
  }
  if (town.lessonSlot?.lessonId === lesson.id) {
    return { kind: 'studying' }
  }
  return { kind: 'open', action: actionOf(lesson, town, copy) }
}

export function lessonCardOf(lesson: Lesson, town: LiveTown, copy: PlayerCopy): LessonCardContent {
  const number = lessonNumberOf(lesson.id, town.overview)
  const { skill } = lesson
  return {
    lessonId: lesson.id,
    title: copy.chrome((catalog) => catalog.schoolLessonTitle({ number })),
    theme: lesson.theme,
    detailLine: copy.chrome(
      (catalog) =>
        `${catalog.schoolLessonWords({ count: lesson.words.length })} · ${catalog.schoolLessonReward(
          { percent: skill.ratePercent, resource: townResourceNameOf(catalog, skill.resource) },
        )}`,
    ),
    studyLabel: copy.chrome(
      (catalog) =>
        `${catalog.schoolLessonStudy({ number })} · ${formatDuration(lesson.durationSeconds)}`,
    ),
    standings: lesson.words.map(({ standing }) => standing),
    enteringWordCount: lesson.enteringWordCount,
    state: lessonStateOf(lesson, town, copy),
  }
}
