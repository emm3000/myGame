import { createRoute } from '@hono/zod-openapi'
import { type LearnerOverview, LearnerOverviewSchema } from '@mygame/contracts'
import type { LessonLibrary, MemoryTerms, ReadLearnerSnapshot } from '@mygame/domain'
import type { Context } from 'hono'
import type { SignedInPlayer } from '#account/infrastructure/http/requirePlayer'
import { respondRefusal } from '#platform/infrastructure/http/respondRefusal'
import { jsonResponse } from '#platform/infrastructure/http/responseDeclarations'
import { signedInDeclaration } from '#platform/infrastructure/http/signedInDeclaration'
import { gatherLearnerView } from './gatherLearnerView'
import { presentLearnerOverview } from './presentLearnerOverview'

export const readLearnerSnapshotDeclaration = createRoute(
  signedInDeclaration({
    method: 'get',
    path: '/',
    responses: {
      200: jsonResponse(
        'The learner’s lessons, texts and next step, read at the request and writing nothing.',
        LearnerOverviewSchema,
      ),
    },
  }),
)

export type ReadLearnerSnapshotControllerDependencies = {
  readonly readLearnerSnapshot: ReadLearnerSnapshot
  readonly lessons: LessonLibrary
  readonly memoryTerms: MemoryTerms
}

export class ReadLearnerSnapshotController {
  constructor(private readonly dependencies: ReadLearnerSnapshotControllerDependencies) {}

  async handle(c: Context<SignedInPlayer>): Promise<Response> {
    const { readLearnerSnapshot, lessons, memoryTerms } = this.dependencies
    const snapshot = await readLearnerSnapshot.execute(c.var.playerId)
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
}
