import { OpenAPIHono } from '@hono/zod-openapi'
import {
  type RequirePlayerDependencies,
  requirePlayer,
} from '#account/infrastructure/http/requirePlayer'
import { honoPathOf } from '#platform/infrastructure/http/honoPath'
import {
  ReadLearnerSnapshotController,
  type ReadLearnerSnapshotControllerDependencies,
  readLearnerSnapshotDeclaration,
} from './ReadLearnerSnapshotController'

export type LearnerRouteDependencies = RequirePlayerDependencies &
  ReadLearnerSnapshotControllerDependencies

export const learnerDeclarations = {
  learner: readLearnerSnapshotDeclaration,
}

export const learnerRoutes = (dependencies: LearnerRouteDependencies): OpenAPIHono => {
  const routes = new OpenAPIHono()
  routes.openAPIRegistry.registerPath(readLearnerSnapshotDeclaration)
  const readLearnerSnapshotController = new ReadLearnerSnapshotController(dependencies)
  routes.on(
    readLearnerSnapshotDeclaration.method,
    honoPathOf(readLearnerSnapshotDeclaration),
    requirePlayer(dependencies),
    (c) => readLearnerSnapshotController.handle(c),
  )
  return routes
}
