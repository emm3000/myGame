import { OpenAPIHono } from '@hono/zod-openapi'
import type { FailureSink } from '@mygame/domain'
import {
  type AccountRouteDependencies,
  accountRoutes,
} from '#account/infrastructure/http/accountRoutes'
import {
  type HoldoutCheckRouteDependencies,
  holdoutCheckRoutes,
} from '#holdout/infrastructure/http/holdoutCheckRoutes'
import { type FrameRouteDependencies, frameRoutes } from '#learning/infrastructure/http/frameRoutes'
import {
  type LearnerRouteDependencies,
  learnerRoutes,
} from '#learning/infrastructure/http/learnerRoutes'
import {
  type LearningRouteDependencies,
  learningRoutes,
} from '#learning/infrastructure/http/learningRoutes'
import {
  type LessonRouteDependencies,
  lessonRoutes,
} from '#learning/infrastructure/http/lessonRoutes'
import {
  type SentenceFeedbackRouteDependencies,
  sentenceFeedbackRoutes,
} from '#learning/infrastructure/http/sentenceFeedbackRoutes'
import { type TextRouteDependencies, textRoutes } from '#learning/infrastructure/http/textRoutes'
import {
  type PlacementRouteDependencies,
  placementRoutes,
} from '#placement/infrastructure/http/placementRoutes'
import { healthRoutes } from '#platform/infrastructure/http/healthRoutes'
import { reportServerFailures } from '#platform/infrastructure/http/reportServerFailures'
import {
  sessionBearerScheme,
  sessionBearerSecurityScheme,
} from '#platform/infrastructure/http/signedInDeclaration'
import {
  type ReportRouteDependencies,
  reportRoutes,
} from '#report/infrastructure/http/reportRoutes'
import { type TownRouteDependencies, townRoutes } from '#town/infrastructure/http/townRoutes'
import {
  type RegionMapRouteDependencies,
  regionMapRoutes,
} from '#town/jobs/infrastructure/http/regionMapRoutes'
import { composeUseCases, type UseCaseDependencies, type UseCases } from './composeUseCases'

type RouteDependencies = AccountRouteDependencies &
  LearnerRouteDependencies &
  LessonRouteDependencies &
  LearningRouteDependencies &
  SentenceFeedbackRouteDependencies &
  TextRouteDependencies &
  FrameRouteDependencies &
  PlacementRouteDependencies &
  HoldoutCheckRouteDependencies &
  ReportRouteDependencies &
  TownRouteDependencies &
  RegionMapRouteDependencies & {
    readonly failureSink: FailureSink
  }

export type AppDependencies = Omit<RouteDependencies, keyof UseCases> & UseCaseDependencies

export const createApp = (adapters: AppDependencies): OpenAPIHono => {
  const dependencies: RouteDependencies = { ...adapters, ...composeUseCases(adapters) }
  const app = new OpenAPIHono()
  app.use(reportServerFailures(dependencies.failureSink))
  app.onError((_error, c) => c.body(null, 500))
  app.openAPIRegistry.registerComponent(
    'securitySchemes',
    sessionBearerScheme,
    sessionBearerSecurityScheme,
  )
  healthRoutes(app)
  app
    .route('/', accountRoutes(dependencies))
    .route('/reviews', learningRoutes(dependencies))
    .route('/', sentenceFeedbackRoutes(dependencies))
    .route('/placement', placementRoutes(dependencies))
    .route('/holdout-checks', holdoutCheckRoutes(dependencies))
    .route('/report', reportRoutes(dependencies))
    .route('/town/map', regionMapRoutes(dependencies))
    .route('/town', townRoutes(dependencies))
    .route('/learner', learnerRoutes(dependencies))
    .route('/lessons', lessonRoutes(dependencies))
    .route('/texts', textRoutes(dependencies))
    .route('/frames', frameRoutes(dependencies))
  app.doc('/openapi.json', {
    openapi: '3.0.0',
    info: { title: 'myGame api', version: '0.0.0' },
  })
  return app
}
