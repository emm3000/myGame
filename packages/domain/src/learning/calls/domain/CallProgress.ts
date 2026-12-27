import type { WordId } from '../../domain/Lesson'

export type CallProgress = {
  readonly line: string
  readonly saidWordIds: ReadonlyArray<WordId>
  readonly isLast: boolean
}
