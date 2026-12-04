import { OpenAPIHono } from '@hono/zod-openapi'
import {
  type RequirePlayerDependencies,
  requirePlayer,
} from '#account/infrastructure/http/requirePlayer'
import { honoPathOf } from '#platform/infrastructure/http/honoPath'
import {
  AskSentenceFeedbackController,
  type AskSentenceFeedbackControllerDependencies,
  askSentenceFeedbackDeclaration,
} from './AskSentenceFeedbackController'

export type SentenceFeedbackRouteDependencies = RequirePlayerDependencies &
  AskSentenceFeedbackControllerDependencies

export const sentenceFeedbackRoutes = (
  dependencies: SentenceFeedbackRouteDependencies,
): OpenAPIHono => {
  const routes = new OpenAPIHono()
  routes.openAPIRegistry.registerPath(askSentenceFeedbackDeclaration)
  const askSentenceFeedbackController = new AskSentenceFeedbackController(dependencies)
  routes.on(
    askSentenceFeedbackDeclaration.method,
    honoPathOf(askSentenceFeedbackDeclaration),
    requirePlayer(dependencies),
    (c) => askSentenceFeedbackController.handle(c),
  )
  return routes
}
