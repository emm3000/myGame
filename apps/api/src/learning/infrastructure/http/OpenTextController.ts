import { createRoute } from '@hono/zod-openapi'
import { type OpenText, OpenTextSchema, ReadTextRequestSchema } from '@mygame/contracts'
import type { LessonLibrary, ReadLearnerSnapshot } from '@mygame/domain'
import type { Context } from 'hono'
import type { SignedInPlayer } from '#account/infrastructure/http/requirePlayer'
import { respondRefusal } from '#platform/infrastructure/http/respondRefusal'
import { jsonResponse } from '#platform/infrastructure/http/responseDeclarations'
import { signedInDeclaration } from '#platform/infrastructure/http/signedInDeclaration'
import { presentOpenText } from './presentOpenText'

export const openTextDeclaration = createRoute(
  signedInDeclaration({
    method: 'get',
    path: '/{textId}',
    request: { params: ReadTextRequestSchema },
    responses: {
      200: jsonResponse(
        'One text the learner’s stage has reached, its sentences as spans, each card word with its support at the read. The read writes nothing.',
        OpenTextSchema,
      ),
      404: { description: 'A text the stage has not reached, or the content lacks. Empty body.' },
    },
  }),
)

export type OpenTextControllerDependencies = {
  readonly readLearnerSnapshot: ReadLearnerSnapshot
  readonly lessons: LessonLibrary
}

export class OpenTextController {
  constructor(private readonly dependencies: OpenTextControllerDependencies) {}

  async handle(c: Context<SignedInPlayer>): Promise<Response> {
    const request = ReadTextRequestSchema.safeParse(c.req.param())
    if (!request.success) {
      return respondRefusal(c, { kind: 'MalformedRequest' })
    }
    const snapshot = await this.dependencies.readLearnerSnapshot.execute(c.var.playerId)
    if (!snapshot.ok) {
      return respondRefusal(c, snapshot.error)
    }
    const text = presentOpenText(request.data.textId, snapshot.value, this.dependencies.lessons)
    if (text === undefined) {
      return c.body(null, 404)
    }
    const body: OpenText = text
    return c.json(body)
  }
}
