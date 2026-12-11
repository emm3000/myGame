import { OpenAPIHono } from '@hono/zod-openapi'
import {
  type RequirePlayerDependencies,
  requirePlayer,
} from '#account/infrastructure/http/requirePlayer'
import { honoPathOf } from '#platform/infrastructure/http/honoPath'
import {
  StartLessonController,
  type StartLessonControllerDependencies,
  startLessonDeclaration,
} from './StartLessonController'

export type LessonRouteDependencies = RequirePlayerDependencies & StartLessonControllerDependencies

export const lessonDeclarations = {
  startLesson: startLessonDeclaration,
}

export const lessonRoutes = (dependencies: LessonRouteDependencies): OpenAPIHono => {
  const routes = new OpenAPIHono()
  routes.openAPIRegistry.registerPath(startLessonDeclaration)
  const startLessonController = new StartLessonController(dependencies)
  routes.on(
    startLessonDeclaration.method,
    honoPathOf(startLessonDeclaration),
    requirePlayer(dependencies),
    (c) => startLessonController.handle(c),
  )
  return routes
}
