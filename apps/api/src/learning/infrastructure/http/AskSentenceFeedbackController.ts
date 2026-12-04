import { createRoute } from '@hono/zod-openapi'
import {
  type SentenceFeedback,
  SentenceFeedbackRequestSchema,
  SentenceFeedbackSchema,
} from '@mygame/contracts'
import type { AskSentenceFeedback } from '@mygame/domain'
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

export const askSentenceFeedbackDeclaration = createRoute(
  signedInDeclaration({
    method: 'post',
    path: '/sentence-feedback',
    request: {
      body: jsonBody(SentenceFeedbackRequestSchema.meta({ id: 'SentenceFeedbackRequest' })),
    },
    responses: {
      200: jsonResponse(
        'Whether a fluent speaker would say the own sentence, with the sentence corrected when not.',
        SentenceFeedbackSchema,
      ),
      400: malformedResponse('body'),
      409: refusalResponse('UnknownWord: the word is in no lesson.'),
      422: refusalResponse('OwnSentenceRefused, with the fault code found before asking.'),
      429: refusalResponse('FeedbackBudgetSpent, with the instant the next check opens.'),
      503: refusalResponse('SentenceFeedbackUnavailable: the sentence was not checked.'),
    },
  }),
)

export type AskSentenceFeedbackControllerDependencies = {
  readonly askSentenceFeedback: AskSentenceFeedback
}

export class AskSentenceFeedbackController {
  constructor(private readonly dependencies: AskSentenceFeedbackControllerDependencies) {}

  async handle(c: Context<SignedInPlayer>): Promise<Response> {
    const request = SentenceFeedbackRequestSchema.safeParse(await readJsonBody(c))
    if (!request.success) {
      return respondRefusal(c, { kind: 'MalformedRequest' })
    }
    const feedback = await this.dependencies.askSentenceFeedback.execute({
      playerId: c.var.playerId,
      ...request.data,
    })
    if (!feedback.ok) {
      return respondRefusal(c, feedback.error)
    }
    const body: SentenceFeedback = feedback.value
    return c.json(body)
  }
}
