import { OpenAPIHono } from '@hono/zod-openapi'
import {
  type RequirePlayerDependencies,
  requirePlayer,
} from '#account/infrastructure/http/requirePlayer'
import { honoPathOf } from '#platform/infrastructure/http/honoPath'
import {
  type BuildingRouteDependencies,
  buildingRoutes,
} from '../../building/infrastructure/http/buildingRoutes'
import { startBuildingWorkDeclaration } from '../../building/infrastructure/http/StartBuildingWorkController'
import { stopBuildingWorkDeclaration } from '../../building/infrastructure/http/StopBuildingWorkController'
import {
  ResolveTownNewsController,
  type ResolveTownNewsControllerDependencies,
  resolveTownNewsDeclaration,
} from '../../news/infrastructure/http/ResolveTownNewsController'
import {
  FoundTownController,
  type FoundTownControllerDependencies,
  foundTownDeclaration,
} from './FoundTownController'
import {
  ResolveCurrentTownController,
  type ResolveCurrentTownControllerDependencies,
  resolveCurrentTownDeclaration,
} from './ResolveCurrentTownController'

export type TownRouteDependencies = RequirePlayerDependencies &
  ResolveCurrentTownControllerDependencies &
  ResolveTownNewsControllerDependencies &
  FoundTownControllerDependencies &
  BuildingRouteDependencies

export const townDeclarations = {
  overview: resolveCurrentTownDeclaration,
  news: resolveTownNewsDeclaration,
  found: foundTownDeclaration,
  startWork: startBuildingWorkDeclaration,
  stopWork: stopBuildingWorkDeclaration,
}

export const townRoutes = (dependencies: TownRouteDependencies): OpenAPIHono => {
  const routes = new OpenAPIHono()
  const signedIn = requirePlayer(dependencies)
  const resolveCurrentTownController = new ResolveCurrentTownController(dependencies)
  const resolveTownNewsController = new ResolveTownNewsController(dependencies)
  const foundTownController = new FoundTownController(dependencies)
  routes.openAPIRegistry.registerPath(resolveCurrentTownDeclaration)
  routes.on(
    resolveCurrentTownDeclaration.method,
    honoPathOf(resolveCurrentTownDeclaration),
    signedIn,
    (c) => resolveCurrentTownController.handle(c),
  )
  routes.openAPIRegistry.registerPath(resolveTownNewsDeclaration)
  routes.on(
    resolveTownNewsDeclaration.method,
    honoPathOf(resolveTownNewsDeclaration),
    signedIn,
    (c) => resolveTownNewsController.handle(c),
  )
  routes.openAPIRegistry.registerPath(foundTownDeclaration)
  routes.on(foundTownDeclaration.method, honoPathOf(foundTownDeclaration), signedIn, (c) =>
    foundTownController.handle(c),
  )
  buildingRoutes(routes, dependencies)
  return routes
}
