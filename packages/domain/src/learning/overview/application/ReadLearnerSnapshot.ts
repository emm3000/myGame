import type { DomainError } from '#DomainError'
import type { Clock } from '#platform/domain/Clock'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import type { LearnerReader } from '../domain/LearnerReader'
import type { LearnerSnapshot } from '../domain/LearnerSnapshot'
import { takeLearnerSnapshot } from './takeLearnerSnapshot'

export type ReadLearnerSnapshotDependencies = {
  readonly learners: LearnerReader
  readonly clock: Clock
}

export class ReadLearnerSnapshot {
  constructor(private readonly dependencies: ReadLearnerSnapshotDependencies) {}

  async execute(playerId: PlayerId): Promise<Result<LearnerSnapshot, DomainError>> {
    const { learners, clock } = this.dependencies
    return takeLearnerSnapshot(playerId, learners, clock.now())
  }
}
