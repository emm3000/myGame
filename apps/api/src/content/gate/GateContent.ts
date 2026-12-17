import type { LessonContentFiles } from '../infrastructure/json/readLessonContentFiles'

export type GateContent = LessonContentFiles & {
  readonly englishMessages: Readonly<Record<string, string>>
  readonly spokenRanks: ReadonlyMap<string, number>
}
