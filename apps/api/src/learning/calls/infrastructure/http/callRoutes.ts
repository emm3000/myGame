import { OpenAPIHono } from '@hono/zod-openapi'
import {
  type RequirePlayerDependencies,
  requirePlayer,
} from '#account/infrastructure/http/requirePlayer'
import { honoPathOf } from '#platform/infrastructure/http/honoPath'
import {
  AnswerCallController,
  type AnswerCallControllerDependencies,
  answerCallDeclaration,
} from './AnswerCallController'
import {
  ReadCallOfferController,
  type ReadCallOfferControllerDependencies,
  readCallOfferDeclaration,
} from './ReadCallOfferController'

export type CallRouteDependencies = RequirePlayerDependencies &
  ReadCallOfferControllerDependencies &
  AnswerCallControllerDependencies

export const callRoutes = (dependencies: CallRouteDependencies): OpenAPIHono => {
  const routes = new OpenAPIHono()
  routes.openAPIRegistry.registerPath(readCallOfferDeclaration)
  routes.openAPIRegistry.registerPath(answerCallDeclaration)
  const signedIn = requirePlayer(dependencies)
  const readCallOfferController = new ReadCallOfferController(dependencies)
  const answerCallController = new AnswerCallController(dependencies)
  routes.on(readCallOfferDeclaration.method, honoPathOf(readCallOfferDeclaration), signedIn, (c) =>
    readCallOfferController.handle(c),
  )
  routes.on(answerCallDeclaration.method, honoPathOf(answerCallDeclaration), signedIn, (c) =>
    answerCallController.handle(c),
  )
  return routes
}
