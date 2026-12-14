import type { OpenAPIHono } from '@hono/zod-openapi'
import {
  type RequirePlayerDependencies,
  requirePlayer,
} from '#account/infrastructure/http/requirePlayer'
import { honoPathOf } from '#platform/infrastructure/http/honoPath'
import {
  MarkTipSeenController,
  type MarkTipSeenControllerDependencies,
  markTipSeenDeclaration,
} from './MarkTipSeenController'

export type GuidanceRouteDependencies = RequirePlayerDependencies &
  MarkTipSeenControllerDependencies

export const guidanceRoutes = (
  routes: OpenAPIHono,
  dependencies: GuidanceRouteDependencies,
): void => {
  const signedIn = requirePlayer(dependencies)
  const markTipSeenController = new MarkTipSeenController(dependencies)
  routes.openAPIRegistry.registerPath(markTipSeenDeclaration)
  routes.on(markTipSeenDeclaration.method, honoPathOf(markTipSeenDeclaration), signedIn, (c) =>
    markTipSeenController.handle(c),
  )
}
