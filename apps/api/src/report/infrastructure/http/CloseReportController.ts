import { createRoute } from '@hono/zod-openapi'
import { CloseReportSchema } from '@mygame/contracts'
import { Instant, type ReportClosings } from '@mygame/domain'
import type { Context } from 'hono'
import type { SignedInPlayer } from '#account/infrastructure/http/requirePlayer'
import { respondRefusal } from '#platform/infrastructure/http/respondRefusal'
import { malformedResponse } from '#platform/infrastructure/http/responseDeclarations'
import { signedInDeclaration } from '#platform/infrastructure/http/signedInDeclaration'

export const closeReportDeclaration = createRoute(
  signedInDeclaration({
    method: 'post',
    path: '/close',
    request: { query: CloseReportSchema },
    responses: {
      204: {
        description:
          'The Report is closed up to readAt, the instant of the Report the player saw, and never past the last Report served; with no readAt, up to the last Report served.',
      },
      400: malformedResponse('readAt'),
    },
  }),
)

export type CloseReportControllerDependencies = {
  readonly reportClosings: ReportClosings
}

export class CloseReportController {
  constructor(private readonly dependencies: CloseReportControllerDependencies) {}

  async handle(c: Context<SignedInPlayer>): Promise<Response> {
    const request = CloseReportSchema.safeParse(c.req.query())
    if (!request.success) {
      return respondRefusal(c, { kind: 'MalformedRequest' })
    }
    const { readAt } = request.data
    await this.dependencies.reportClosings.close(
      c.var.playerId,
      readAt === undefined ? undefined : Instant.fromEpochMilliseconds(Date.parse(readAt)),
    )
    return c.body(null, 204)
  }
}
