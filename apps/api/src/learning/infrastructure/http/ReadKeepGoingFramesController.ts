import { createRoute } from '@hono/zod-openapi'
import { type KeepGoingFrames, KeepGoingFramesSchema } from '@mygame/contracts'
import type { LessonLibrary, MemoryTerms, ReadLearnerSnapshot } from '@mygame/domain'
import type { Context } from 'hono'
import type { SignedInPlayer } from '#account/infrastructure/http/requirePlayer'
import { respondRefusal } from '#platform/infrastructure/http/respondRefusal'
import { jsonResponse } from '#platform/infrastructure/http/responseDeclarations'
import { signedInDeclaration } from '#platform/infrastructure/http/signedInDeclaration'
import { presentKeepGoingFrames } from './presentKeepGoingFrames'

export const readKeepGoingFramesDeclaration = createRoute(
  signedInDeclaration({
    method: 'get',
    path: '/',
    responses: {
      200: jsonResponse(
        'The frames Keep going offers: each reviewed word whose next review is the content’s line or more away, in an order fixed per UTC day of the read, at most the content’s cap, each frame as spans with its card words supported at the read. The read writes nothing.',
        KeepGoingFramesSchema,
      ),
    },
  }),
)

export type ReadKeepGoingFramesControllerDependencies = {
  readonly readLearnerSnapshot: ReadLearnerSnapshot
  readonly lessons: LessonLibrary
  readonly memoryTerms: MemoryTerms
}

export class ReadKeepGoingFramesController {
  constructor(private readonly dependencies: ReadKeepGoingFramesControllerDependencies) {}

  async handle(c: Context<SignedInPlayer>): Promise<Response> {
    const snapshot = await this.dependencies.readLearnerSnapshot.execute(c.var.playerId)
    if (!snapshot.ok) {
      return respondRefusal(c, snapshot.error)
    }
    const frames = presentKeepGoingFrames(
      snapshot.value,
      this.dependencies.lessons,
      this.dependencies.memoryTerms,
    )
    if (!frames.ok) {
      return respondRefusal(c, frames.error)
    }
    const body: KeepGoingFrames = frames.value
    return c.json(body)
  }
}
