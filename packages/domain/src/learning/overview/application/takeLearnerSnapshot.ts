import type { DomainError } from '#DomainError'
import type { PlayerId } from '#player/PlayerId'
import { ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import type { LearnerReader } from '../domain/LearnerReader'
import type { LearnerSnapshot } from '../domain/LearnerSnapshot'

export const takeLearnerSnapshot = async (
  playerId: PlayerId,
  learners: LearnerReader,
  at: Instant,
): Promise<Result<LearnerSnapshot, DomainError>> => {
  const stored = await learners.storedLearnerOf(playerId)
  return stored.ok ? ok({ ...stored.value, at }) : stored
}
