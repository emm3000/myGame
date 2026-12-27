import { err, ok, type Result, type ServiceFailure } from '@mygame/domain'
import { z } from 'zod'

const ServiceFailureSchema = z.object({ failure: z.string().regex(/^[A-Za-z]{1,64}$/) })

const readJson = async (response: Response): Promise<unknown> => {
  const text = await response.text()
  try {
    return JSON.parse(text)
  } catch {
    return undefined
  }
}

const namedFailureOf = (body: unknown): string => {
  const parsed = ServiceFailureSchema.safeParse(body)
  return parsed.success ? parsed.data.failure : 'Unavailable'
}

const isTimeout = (error: unknown): boolean =>
  error instanceof DOMException && error.name === 'TimeoutError'

export class AiServiceClient {
  constructor(
    private readonly serviceUrl: string,
    private readonly token: string,
    private readonly waitMilliseconds: number,
  ) {}

  async post(
    path: string,
    body: unknown,
    refusedFailure: string,
  ): Promise<Result<unknown, ServiceFailure>> {
    try {
      const response = await fetch(new URL(path, this.serviceUrl), {
        method: 'POST',
        headers: {
          authorization: `Bearer ${this.token}`,
          'content-type': 'application/json',
        },
        body: JSON.stringify(body),
        signal: AbortSignal.timeout(this.waitMilliseconds),
      })
      switch (response.status) {
        case 200:
          return ok(await readJson(response))
        case 401:
          return err({ failure: 'Unauthorized' })
        case 422:
          return err({ failure: refusedFailure })
        case 503:
          return err({ failure: namedFailureOf(await readJson(response)) })
        default:
          return err({ failure: 'UnexpectedStatus' })
      }
    } catch (error) {
      return err({ failure: isTimeout(error) ? 'TimedOut' : 'Unreachable' })
    }
  }
}
