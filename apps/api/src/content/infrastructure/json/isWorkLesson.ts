import type { LessonOfFiles } from './readLessonContentFiles'

export const isWorkLesson = ({ words }: LessonOfFiles): boolean =>
  words.length > 0 && words.every(({ source }) => source === 'work')
