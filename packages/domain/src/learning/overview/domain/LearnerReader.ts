import type { StoredScaffold } from '#account/domain/StoredScaffold'
import type { DomainError } from '#DomainError'
import type { PlacementScore } from '#placement/domain/Placement'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import type { BandStart } from '../../curriculum/domain/BandStart'
import type { HeldCard } from '../../domain/HeldCard'
import type { RetainedLesson } from '../../retention/domain/RetainedLesson'

export type StoredLearner = StoredScaffold & {
  readonly cards: ReadonlyArray<HeldCard>
  readonly retainedLessons: ReadonlyArray<Pick<RetainedLesson, 'lessonId'>>
  readonly bandStarts: ReadonlyArray<BandStart>
  readonly placementScores: ReadonlyArray<PlacementScore>
}

export interface LearnerReader {
  storedLearnerOf(playerId: PlayerId): Promise<Result<StoredLearner, DomainError>>
}
