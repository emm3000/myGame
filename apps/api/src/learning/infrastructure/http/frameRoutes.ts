import { OpenAPIHono } from '@hono/zod-openapi'
import {
  type RequirePlayerDependencies,
  requirePlayer,
} from '#account/infrastructure/http/requirePlayer'
import { honoPathOf } from '#platform/infrastructure/http/honoPath'
import {
  ReadKeepGoingFramesController,
  type ReadKeepGoingFramesControllerDependencies,
  readKeepGoingFramesDeclaration,
} from './ReadKeepGoingFramesController'

export type FrameRouteDependencies = RequirePlayerDependencies &
  ReadKeepGoingFramesControllerDependencies

export const frameDeclarations = {
  keepGoingFrames: readKeepGoingFramesDeclaration,
}

export const frameRoutes = (dependencies: FrameRouteDependencies): OpenAPIHono => {
  const routes = new OpenAPIHono()
  routes.openAPIRegistry.registerPath(readKeepGoingFramesDeclaration)
  const readKeepGoingFramesController = new ReadKeepGoingFramesController(dependencies)
  routes.on(
    readKeepGoingFramesDeclaration.method,
    honoPathOf(readKeepGoingFramesDeclaration),
    requirePlayer(dependencies),
    (c) => readKeepGoingFramesController.handle(c),
  )
  return routes
}
