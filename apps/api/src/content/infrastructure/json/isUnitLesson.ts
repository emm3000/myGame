import { isUnitLemma } from '@mygame/domain'
import type { LessonOfFiles } from './readLessonContentFiles'

export const isUnitLesson = ({ words }: LessonOfFiles): boolean =>
  words.every(({ lemma }) => isUnitLemma(lemma))
