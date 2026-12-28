import { createRoute } from '@hono/zod-openapi'
import {
  type CallProgress,
  CallProgressSchema,
  CallReplyRequestSchema,
  CallRequestSchema,
} from '@mygame/contracts'
import type { ReplyToCaller } from '@mygame/domain'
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

export const replyToCallerDeclaration = createRoute(
  signedInDeclaration({
    method: 'post',
    path: '/{callId}/replies',
    request: {
      params: CallRequestSchema,
      body: jsonBody(CallReplyRequestSchema.meta({ id: 'CallReplyRequest' })),
    },
    responses: {
      200: jsonResponse(
        "The caller's next line, the call phrases said so far and whether the line is the goodbye. The next turn's number is a new reply, and the last one again a resend. No text of the call is stored.",
        CallProgressSchema,
      ),
      400: malformedResponse('path or body'),
      404: refusalResponse("UnknownCall, for another player's call too."),
      409: refusalResponse(
        'CallOver: a new reply after the goodbye, or a resend past the two of a call.',
      ),
      422: refusalResponse(
        'ReplyRefused, with the fault code found before anything is counted; outOfTurn is a number that is neither the next turn nor the last, or a conversation that does not hold every turn before it.',
      ),
      429: refusalResponse(
        'CallBudgetSpent, at the first reply alone, with the instant the next call opens.',
      ),
      503: refusalResponse(
        'CallUnavailable: the reply counts and its line never came, with the resends left and the call phrases said so far.',
      ),
    },
  }),
)

export type ReplyToCallerControllerDependencies = {
  readonly replyToCaller: ReplyToCaller
}

export class ReplyToCallerController {
  constructor(private readonly dependencies: ReplyToCallerControllerDependencies) {}

  async handle(c: Context<SignedInPlayer>): Promise<Response> {
    const path = CallRequestSchema.safeParse(c.req.param())
    const request = CallReplyRequestSchema.safeParse(await readJsonBody(c))
    if (!path.success || !request.success) {
      return respondRefusal(c, { kind: 'MalformedRequest' })
    }
    const progress = await this.dependencies.replyToCaller.execute({
      playerId: c.var.playerId,
      callId: path.data.callId,
      ...request.data,
    })
    if (!progress.ok) {
      return respondRefusal(c, progress.error)
    }
    const { line, saidWordIds, isLast } = progress.value
    const body: CallProgress = { line, saidWordIds: [...saidWordIds], isLast }
    return c.json(body)
  }
}
