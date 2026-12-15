import { createRoute } from '@hono/zod-openapi'
import {
  type ReviewAnswer,
  ReviewAnswerSchema,
  ReviewRequestSchema,
  SentenceGradeRequestSchema,
} from '@mygame/contracts'
import type { MemoryTerms, SubmitSentenceGrade } from '@mygame/domain'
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
import { gatherReviewVerdict } from './gatherReviewVerdict'
import { presentReviewVerdict } from './presentReviewVerdict'

export const submitSentenceGradeDeclaration = createRoute(
  signedInDeclaration({
    method: 'post',
    path: '/{wordId}/grade',
    request: {
      params: ReviewRequestSchema,
      body: jsonBody(SentenceGradeRequestSchema.meta({ id: 'SentenceGradeRequest' })),
    },
    responses: {
      200: jsonResponse(
        'The rated verdict of the learner’s own grade of a compared sentence: close, or wrong for a missed word.',
        ReviewAnswerSchema,
      ),
      400: malformedResponse('path or body'),
      409: refusalResponse('UnknownWord, WordNotHeld or ReviewNotDue, or NoSentenceToGrade.'),
    },
  }),
)

export type SubmitSentenceGradeControllerDependencies = {
  readonly submitSentenceGrade: SubmitSentenceGrade
  readonly memoryTerms: MemoryTerms
}

export class SubmitSentenceGradeController {
  constructor(private readonly dependencies: SubmitSentenceGradeControllerDependencies) {}

  async handle(c: Context<SignedInPlayer>): Promise<Response> {
    const path = ReviewRequestSchema.safeParse(c.req.param())
    const request = SentenceGradeRequestSchema.safeParse(await readJsonBody(c))
    if (!path.success || !request.success) {
      return respondRefusal(c, { kind: 'MalformedRequest' })
    }
    const { submitSentenceGrade, memoryTerms } = this.dependencies
    const outcome = await submitSentenceGrade.execute({
      playerId: c.var.playerId,
      wordId: path.data.wordId,
      grade: request.data.grade,
    })
    if (!outcome.ok) {
      return respondRefusal(c, outcome.error)
    }
    const verdict = gatherReviewVerdict(outcome.value, memoryTerms)
    if (!verdict.ok) {
      return respondRefusal(c, verdict.error)
    }
    const body: ReviewAnswer = { verdict: presentReviewVerdict(verdict.value) }
    return c.json(body)
  }
}
