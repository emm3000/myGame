import { createRoute } from '@hono/zod-openapi'
import { type CallOffer, CallOfferSchema } from '@mygame/contracts'
import type { ReadCallOffer } from '@mygame/domain'
import type { Context } from 'hono'
import type { SignedInPlayer } from '#account/infrastructure/http/requirePlayer'
import { refusalResponse } from '#platform/infrastructure/http/refusalResponse'
import { respondRefusal } from '#platform/infrastructure/http/respondRefusal'
import { jsonResponse } from '#platform/infrastructure/http/responseDeclarations'
import { signedInDeclaration } from '#platform/infrastructure/http/signedInDeclaration'

export const readCallOfferDeclaration = createRoute(
  signedInDeclaration({
    method: 'get',
    path: '/offer',
    responses: {
      200: jsonResponse(
        'The three phrases a call would ask for now, each with its meaning in the scaffold language, or its definition with none. The read writes nothing and spends nothing.',
        CallOfferSchema,
      ),
      409: refusalResponse(
        'NotEnoughCallPhrases: the learner can use fewer than three units of the story now.',
      ),
      429: refusalResponse('CallBudgetSpent, with the instant the next call opens.'),
    },
  }),
)

export type ReadCallOfferControllerDependencies = {
  readonly readCallOffer: ReadCallOffer
}

export class ReadCallOfferController {
  constructor(private readonly dependencies: ReadCallOfferControllerDependencies) {}

  async handle(c: Context<SignedInPlayer>): Promise<Response> {
    const phrases = await this.dependencies.readCallOffer.execute(c.var.playerId)
    if (!phrases.ok) {
      return respondRefusal(c, phrases.error)
    }
    const body: CallOffer = { phrases: [...phrases.value] }
    return c.json(body)
  }
}
