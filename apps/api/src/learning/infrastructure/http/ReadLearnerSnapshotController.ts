import { createRoute } from '@hono/zod-openapi'
import { LearnerOverviewSchema } from '@mygame/contracts'
import type { ReadLearnerSnapshot } from '@mygame/domain'
import type { Context } from 'hono'
import type { SignedInPlayer } from '#account/infrastructure/http/requirePlayer'
import { jsonResponse } from '#platform/infrastructure/http/responseDeclarations'
import { signedInDeclaration } from '#platform/infrastructure/http/signedInDeclaration'
import {
  type RespondLearnerSnapshotDependencies,
  respondLearnerSnapshot,
} from './respondLearnerSnapshot'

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

export type ReadLearnerSnapshotControllerDependencies = RespondLearnerSnapshotDependencies & {
  readonly readLearnerSnapshot: ReadLearnerSnapshot
}

export class ReadLearnerSnapshotController {
  constructor(private readonly dependencies: ReadLearnerSnapshotControllerDependencies) {}

  async handle(c: Context<SignedInPlayer>): Promise<Response> {
    const snapshot = await this.dependencies.readLearnerSnapshot.execute(c.var.playerId)
    return respondLearnerSnapshot(c, snapshot, this.dependencies)
  }
}
