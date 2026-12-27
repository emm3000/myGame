import type { StoryContent } from '@mygame/contracts'
import type { LessonContentFiles } from '../infrastructure/json/readLessonContentFiles'

export type GateContent = LessonContentFiles & {
  readonly story: StoryContent
  readonly englishMessages: Readonly<Record<string, string>>
  readonly spokenRanks: ReadonlyMap<string, number>
}
