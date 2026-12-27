import { createRoute } from '@hono/zod-openapi'
import { type AnsweredCall, AnsweredCallSchema } from '@mygame/contracts'
import type { AnswerCall } from '@mygame/domain'
import type { Context } from 'hono'
import type { SignedInPlayer } from '#account/infrastructure/http/requirePlayer'
import { refusalResponse } from '#platform/infrastructure/http/refusalResponse'
import { respondRefusal } from '#platform/infrastructure/http/respondRefusal'
import { jsonResponse } from '#platform/infrastructure/http/responseDeclarations'
import { signedInDeclaration } from '#platform/infrastructure/http/signedInDeclaration'

export const answerCallDeclaration = createRoute(
  signedInDeclaration({
    method: 'post',
    path: '/',
    responses: {
      200: jsonResponse(
        "The stored call: its id, the three phrases it asks for, which may differ from the offer's, and the caller's first line. The player's earlier call with no reply is deleted.",
        AnsweredCallSchema,
      ),
      409: refusalResponse(
        'NotEnoughCallPhrases: the learner can use fewer than three units of the story now.',
      ),
      429: refusalResponse('CallBudgetSpent, with the instant the next call opens.'),
    },
  }),
)

export type AnswerCallControllerDependencies = {
  readonly answerCall: AnswerCall
}

export class AnswerCallController {
  constructor(private readonly dependencies: AnswerCallControllerDependencies) {}

  async handle(c: Context<SignedInPlayer>): Promise<Response> {
    const answered = await this.dependencies.answerCall.execute(c.var.playerId)
    if (!answered.ok) {
      return respondRefusal(c, answered.error)
    }
    const { callId, phrases, firstLine } = answered.value
    const body: AnsweredCall = { callId, phrases: [...phrases], firstLine }
    return c.json(body)
  }
}
