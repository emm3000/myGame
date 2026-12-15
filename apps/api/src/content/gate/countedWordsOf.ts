import type { LessonOfFiles } from '../infrastructure/json/readLessonContentFiles'
import type { GateContent } from './GateContent'

const isAdmittedAt = (lesson: LessonOfFiles, schoolLevel: number): boolean =>
  lesson.content.requiredSchoolLevel <= schoolLevel

export const countedWordsOf = (content: GateContent, schoolLevel: number): number =>
  content.lessons
    .filter((lesson) => isAdmittedAt(lesson, schoolLevel))
    .reduce((count, { words }) => count + words.length, 0)
