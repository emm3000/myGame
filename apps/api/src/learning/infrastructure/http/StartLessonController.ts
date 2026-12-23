import { createRoute } from '@hono/zod-openapi'
import { LearnerOverviewSchema, StartLessonRequestSchema } from '@mygame/contracts'
import type { StartLesson } from '@mygame/domain'
import type { Context } from 'hono'
import type { SignedInPlayer } from '#account/infrastructure/http/requirePlayer'
import { readJsonBody } from '#platform/infrastructure/http/readJsonBody'
import { refusalResponse } from '#platform/infrastructure/http/refusalResponse'
import { respondRefusal } from '#platform/infrastructure/http/respondRefusal'
import {
  jsonBody,
  jsonResponse,
  malformedResponse,
} from '#platform/infrastructure/http/responseDeclarations'
import { signedInDeclaration } from '#platform/infrastructure/http/signedInDeclaration'
import {
  type RespondLearnerSnapshotDependencies,
  respondLearnerSnapshot,
} from './respondLearnerSnapshot'

export const startLessonDeclaration = createRoute(
  signedInDeclaration({
    method: 'post',
    path: '/',
    request: { body: jsonBody(StartLessonRequestSchema.meta({ id: 'StartLessonRequest' })) },
    responses: {
      200: jsonResponse(
        'The learner, with a card entered for each word of the lesson they held none of.',
        LearnerOverviewSchema,
      ),
      400: malformedResponse('body'),
      404: { description: 'LessonNotFound, for a lesson the curriculum lacks. Empty body.' },
      409: refusalResponse('LessonAlreadyStudied, for a lesson whose every word holds a card.'),
    },
  }),
)

export type StartLessonControllerDependencies = RespondLearnerSnapshotDependencies & {
  readonly startLesson: StartLesson
}

export class StartLessonController {
  constructor(private readonly dependencies: StartLessonControllerDependencies) {}

  async handle(c: Context<SignedInPlayer>): Promise<Response> {
    const request = StartLessonRequestSchema.safeParse(await readJsonBody(c))
    if (!request.success) {
      return respondRefusal(c, { kind: 'MalformedRequest' })
    }
    const started = await this.dependencies.startLesson.execute({
      playerId: c.var.playerId,
      lessonId: request.data.lessonId,
    })
    return respondLearnerSnapshot(c, started, this.dependencies)
  }
}
