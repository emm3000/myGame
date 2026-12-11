import { OpenAPIHono } from '@hono/zod-openapi'
import {
  type RequirePlayerDependencies,
  requirePlayer,
} from '#account/infrastructure/http/requirePlayer'
import { honoPathOf } from '#platform/infrastructure/http/honoPath'
import {
  OpenTextController,
  type OpenTextControllerDependencies,
  openTextDeclaration,
} from './OpenTextController'

export type TextRouteDependencies = RequirePlayerDependencies & OpenTextControllerDependencies

export const textDeclarations = {
  openText: openTextDeclaration,
}

export const textRoutes = (dependencies: TextRouteDependencies): OpenAPIHono => {
  const routes = new OpenAPIHono()
  routes.openAPIRegistry.registerPath(openTextDeclaration)
  const openTextController = new OpenTextController(dependencies)
  routes.on(
    openTextDeclaration.method,
    honoPathOf(openTextDeclaration),
    requirePlayer(dependencies),
    (c) => openTextController.handle(c),
  )
  return routes
}
