import { fileURLToPath } from 'node:url'
import { Client } from 'pg'
import { createApp } from './app'
import { type ComposedServer, composeServer } from './composeServer'
import { fixedRecordAdapters } from './fixedRecordAdapters'

export type ScriptedRequest = {
  readonly method: string
  readonly path: string
  readonly headers: Readonly<Record<string, string>>
  readonly body?: string
}

export type ScriptedSitting = {
  readonly instant: string
  readonly seeds: ReadonlyArray<string>
  readonly exchanges: ReadonlyArray<ScriptedRequest>
}

export type RouteSittings = readonly [ScriptedSitting, ...ReadonlyArray<ScriptedSitting>]

type RecordedExchange = {
  readonly request: ScriptedRequest
  readonly answer: {
    readonly status: number
    readonly setCookies: ReadonlyArray<string>
    readonly body: string
  }
}

export type RecordedSitting = Omit<ScriptedSitting, 'exchanges'> & {
  readonly exchanges: ReadonlyArray<RecordedExchange>
}

const bytesOf = (body: string | undefined): Uint8Array<ArrayBuffer> | null =>
  body === undefined ? null : new TextEncoder().encode(body)

const recordEnvironment = {
  SMTP_URL: 'smtp://127.0.0.1:1',
  MAIL_FROM: 'myGame <no-reply@mygame.local>',
  WEB_URL: 'http://localhost:3259',
  AI_SERVICE_URL: 'http://127.0.0.1:1',
  AI_SERVICE_TOKEN: 'record-token',
}

const emptyDatabase = 'TRUNCATE players CASCADE'

export const recordContent = fileURLToPath(new URL('../recordContent/', import.meta.url))

const recordSitting = async (
  server: ComposedServer,
  client: Client,
  { instant, seeds, exchanges }: ScriptedSitting,
): Promise<RecordedSitting> => {
  const app = createApp({ ...server, ...fixedRecordAdapters(instant) })
  for (const statement of [emptyDatabase, ...seeds]) {
    await client.query(statement)
  }
  const recorded: Array<RecordedExchange> = []
  for (const request of exchanges) {
    const { method, path, headers, body } = request
    const response = await app.request(path, { method, headers, body: bytesOf(body) })
    await server.afterResponse.settled()
    const answer = {
      status: response.status,
      setCookies: response.headers.getSetCookie(),
      body: await response.text(),
    }
    recorded.push({ request, answer })
  }
  return { instant, seeds, exchanges: recorded }
}

export const recordSittings = async (
  databaseUrl: string,
  sittings: ReadonlyArray<ScriptedSitting>,
): Promise<ReadonlyArray<RecordedSitting>> => {
  const server = composeServer({ ...recordEnvironment, DATABASE_URL: databaseUrl }, recordContent)
  const client = new Client({ connectionString: databaseUrl })
  await client.connect()
  try {
    const recorded: Array<RecordedSitting> = []
    for (const sitting of sittings) {
      recorded.push(await recordSitting(server, client, sitting))
    }
    return recorded
  } finally {
    await client.end()
    await server.close()
  }
}
