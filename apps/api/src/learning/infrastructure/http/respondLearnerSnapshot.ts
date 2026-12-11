import type { LearnerOverview } from '@mygame/contracts'
import type {
  DomainError,
  LearnerSnapshot,
  LessonLibrary,
  MemoryTerms,
  Result,
} from '@mygame/domain'
import type { Context } from 'hono'
import { respondRefusal } from '#platform/infrastructure/http/respondRefusal'
import { gatherLearnerView } from './gatherLearnerView'
import { presentLearnerOverview } from './presentLearnerOverview'

export type RespondLearnerSnapshotDependencies = {
  readonly lessons: LessonLibrary
  readonly memoryTerms: MemoryTerms
}

export const respondLearnerSnapshot = (
  c: Context,
  snapshot: Result<LearnerSnapshot, DomainError>,
  { lessons, memoryTerms }: RespondLearnerSnapshotDependencies,
): Response => {
  if (!snapshot.ok) {
    return respondRefusal(c, snapshot.error)
  }
  const view = gatherLearnerView(snapshot.value, lessons, memoryTerms)
  if (!view.ok) {
    return respondRefusal(c, view.error)
  }
  const body: LearnerOverview = presentLearnerOverview(snapshot.value, view.value)
  return c.json(body)
}
