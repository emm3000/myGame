import { createRoute } from '@hono/zod-openapi'
import { LearnerWordsSchema } from '@mygame/contracts'
import type { ReadLearnerWords } from '@mygame/domain'
import type { Context } from 'hono'
import type { SignedInPlayer } from '#account/infrastructure/http/requirePlayer'
import { respondRefusal } from '#platform/infrastructure/http/respondRefusal'
import { jsonResponse } from '#platform/infrastructure/http/responseDeclarations'
import { signedInDeclaration } from '#platform/infrastructure/http/signedInDeclaration'
import { presentLearnerWords } from './presentLearnerWords'

export const readLearnerWordsDeclaration = createRoute(
  signedInDeclaration({
    method: 'get',
    path: '/',
    responses: {
      200: jsonResponse(
        'The words the learner holds a card for and may be shown outside their reviews, in the order of the curriculum, each with its standing, its meaning and its anchor frame as spans; the ones to work on, with how often each was missed in its last reviews; the ids of the words learned last, two at most; and how many words are kept for their review. The read writes nothing.',
        LearnerWordsSchema,
      ),
    },
  }),
)

export type ReadLearnerWordsControllerDependencies = {
  readonly readLearnerWords: ReadLearnerWords
}

export class ReadLearnerWordsController {
  constructor(private readonly dependencies: ReadLearnerWordsControllerDependencies) {}

  async handle(c: Context<SignedInPlayer>): Promise<Response> {
    const words = await this.dependencies.readLearnerWords.execute(c.var.playerId)
    return words.ok ? c.json(presentLearnerWords(words.value)) : respondRefusal(c, words.error)
  }
}
