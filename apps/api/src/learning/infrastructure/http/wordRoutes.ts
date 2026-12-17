import { OpenAPIHono } from '@hono/zod-openapi'
import {
  type RequirePlayerDependencies,
  requirePlayer,
} from '#account/infrastructure/http/requirePlayer'
import { honoPathOf } from '#platform/infrastructure/http/honoPath'
import {
  ReadLearnerWordsController,
  type ReadLearnerWordsControllerDependencies,
  readLearnerWordsDeclaration,
} from './ReadLearnerWordsController'

export type WordRouteDependencies = RequirePlayerDependencies &
  ReadLearnerWordsControllerDependencies

export const wordDeclarations = {
  learnerWords: readLearnerWordsDeclaration,
}

export const wordRoutes = (dependencies: WordRouteDependencies): OpenAPIHono => {
  const routes = new OpenAPIHono()
  routes.openAPIRegistry.registerPath(readLearnerWordsDeclaration)
  const readLearnerWordsController = new ReadLearnerWordsController(dependencies)
  routes.on(
    readLearnerWordsDeclaration.method,
    honoPathOf(readLearnerWordsDeclaration),
    requirePlayer(dependencies),
    (c) => readLearnerWordsController.handle(c),
  )
  return routes
}
