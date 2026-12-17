import { OpenAPIHono } from '@hono/zod-openapi'
import {
  type RequirePlayerDependencies,
  requirePlayer,
} from '#account/infrastructure/http/requirePlayer'
import { honoPathOf } from '#platform/infrastructure/http/honoPath'
import {
  ReadLessonController,
  type ReadLessonControllerDependencies,
  readLessonDeclaration,
} from './ReadLessonController'
import {
  StartLessonController,
  type StartLessonControllerDependencies,
  startLessonDeclaration,
} from './StartLessonController'

export type LessonRouteDependencies = RequirePlayerDependencies &
  StartLessonControllerDependencies &
  ReadLessonControllerDependencies

export const lessonDeclarations = {
  startLesson: startLessonDeclaration,
  readLesson: readLessonDeclaration,
}

export const lessonRoutes = (dependencies: LessonRouteDependencies): OpenAPIHono => {
  const routes = new OpenAPIHono()
  for (const declaration of Object.values(lessonDeclarations)) {
    routes.openAPIRegistry.registerPath(declaration)
  }
  const signedIn = requirePlayer(dependencies)
  const startLessonController = new StartLessonController(dependencies)
  const readLessonController = new ReadLessonController(dependencies)
  routes.on(startLessonDeclaration.method, honoPathOf(startLessonDeclaration), signedIn, (c) =>
    startLessonController.handle(c),
  )
  routes.on(readLessonDeclaration.method, honoPathOf(readLessonDeclaration), signedIn, (c) =>
    readLessonController.handle(c),
  )
  return routes
}
