import type { Lesson } from '#learning/domain/Lesson'
import { type ChromePhase, chromePhaseOf } from '#learning/scaffold/domain/chromePhaseOf'
import type { Refusal } from '#platform/domain/Refusal'
import { err, ok, type Result } from '#Result'
import type { StoredPlayer } from '../domain/Accounts'
import type { ChromeProgressReader } from '../domain/ChromeProgressReader'

export type ReadChromePhaseDependencies = {
  readonly chromeProgress: ChromeProgressReader
  readonly lessons: { chromeLessons(): ReadonlyArray<Lesson> }
}

export class ReadChromePhase {
  constructor(private readonly dependencies: ReadChromePhaseDependencies) {}

  async execute({ id, scaffold }: StoredPlayer): Promise<Result<ChromePhase, Refusal>> {
    const { chromeProgress, lessons } = this.dependencies
    const progress = await chromeProgress.chromeProgressOf(id)
    if (progress === undefined) {
      return err({ kind: 'SignedOut' })
    }
    const { cards, retainedLessons } = progress
    return ok(chromePhaseOf(scaffold, lessons.chromeLessons(), cards, retainedLessons))
  }
}
