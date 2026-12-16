import type { LearnerOverview } from '@mygame/contracts'
import type { ArtTag } from '../art/ArtTag'
import { lessonNumberOf } from '../learner/lessonNumberOf'
import { frameTextOf } from '../review/frameTextOf'
import { wordArtOf } from './wordArtOf'

type LessonWordState = LearnerOverview['lessons'][number]['words'][number]

type WordReading = NonNullable<LessonWordState['reading']>

export type LessonWord = Omit<WordReading, 'frame'> & {
  readonly frame: string
  readonly art: ReadonlyArray<ArtTag> | undefined
  readonly support: LessonWordState['support']
}

export interface LessonWords {
  readonly number: number
  readonly theme: string
  readonly words: readonly [LessonWord, ...ReadonlyArray<LessonWord>]
}

const readableWordOf = ({ reading, support }: LessonWordState): ReadonlyArray<LessonWord> =>
  reading === null
    ? []
    : [{ ...reading, frame: frameTextOf(reading.frame), art: wordArtOf(reading.word), support }]

export function lessonWordsOf(
  overview: LearnerOverview,
  lessonId: string,
): LessonWords | undefined {
  const lesson = overview.lessons.find(({ id }) => id === lessonId)
  const [first, ...rest] = (lesson?.words ?? []).flatMap(readableWordOf)
  if (lesson === undefined || first === undefined) {
    return undefined
  }
  return {
    number: lessonNumberOf(lessonId, overview),
    theme: lesson.theme,
    words: [first, ...rest],
  }
}
