import type { DomainError } from '#DomainError'
import type { Clock } from '#platform/domain/Clock'
import type { PlayerId } from '#player/PlayerId'
import { ok, type Result } from '#Result'
import type { LearnerReader } from '../domain/LearnerReader'
import type { LearnerSnapshot } from '../domain/LearnerSnapshot'

export type ReadLearnerSnapshotDependencies = {
  readonly learners: LearnerReader
  readonly clock: Clock
}

export class ReadLearnerSnapshot {
  constructor(private readonly dependencies: ReadLearnerSnapshotDependencies) {}

  async execute(playerId: PlayerId): Promise<Result<LearnerSnapshot, DomainError>> {
    const stored = await this.dependencies.learners.storedLearnerOf(playerId)
    return stored.ok ? ok({ ...stored.value, at: this.dependencies.clock.now() }) : stored
  }
}
