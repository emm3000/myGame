import { createRoute } from '@hono/zod-openapi'
import { type LessonReading, LessonReadingSchema, ReadLessonRequestSchema } from '@mygame/contracts'
import type { LessonLibrary, MemoryTerms, ReadLearnerSnapshot } from '@mygame/domain'
import type { Context } from 'hono'
import type { SignedInPlayer } from '#account/infrastructure/http/requirePlayer'
import { respondRefusal } from '#platform/infrastructure/http/respondRefusal'
import { jsonResponse } from '#platform/infrastructure/http/responseDeclarations'
import { signedInDeclaration } from '#platform/infrastructure/http/signedInDeclaration'
import { presentLessonReading } from './presentLessonReading'

export const readLessonDeclaration = createRoute(
  signedInDeclaration({
    method: 'get',
    path: '/{lessonId}',
    request: { params: ReadLessonRequestSchema },
    responses: {
      200: jsonResponse(
        'One lesson of the curriculum, studied or not: each word the learner may be shown outside its review, with its support and its anchor frame as spans at the read, and how many are kept for their review. The read writes nothing.',
        LessonReadingSchema,
      ),
      404: { description: 'LessonNotFound, for a lesson the curriculum lacks. Empty body.' },
    },
  }),
)

export type ReadLessonControllerDependencies = {
  readonly readLearnerSnapshot: ReadLearnerSnapshot
  readonly lessons: LessonLibrary
  readonly memoryTerms: MemoryTerms
}

export class ReadLessonController {
  constructor(private readonly dependencies: ReadLessonControllerDependencies) {}

  async handle(c: Context<SignedInPlayer>): Promise<Response> {
    const request = ReadLessonRequestSchema.safeParse(c.req.param())
    if (!request.success) {
      return respondRefusal(c, { kind: 'MalformedRequest' })
    }
    const { readLearnerSnapshot, lessons, memoryTerms } = this.dependencies
    const snapshot = await readLearnerSnapshot.execute(c.var.playerId)
    if (!snapshot.ok) {
      return respondRefusal(c, snapshot.error)
    }
    const reading = presentLessonReading(
      request.data.lessonId,
      snapshot.value,
      lessons,
      memoryTerms,
    )
    if (!reading.ok) {
      return respondRefusal(c, reading.error)
    }
    const body: LessonReading = reading.value
    return c.json(body)
  }
}
