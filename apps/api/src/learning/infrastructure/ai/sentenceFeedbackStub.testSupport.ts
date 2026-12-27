import { EventEmitter, once } from 'node:events'
import { createServer, type IncomingMessage, type Server, type ServerResponse } from 'node:http'
import type { AddressInfo } from 'node:net'

export type StubReply =
  | { readonly kind: 'answer'; readonly status: number; readonly body: unknown }
  | { readonly kind: 'text'; readonly status: number; readonly text: string }
  | { readonly kind: 'stall'; readonly status: number }
  | { readonly kind: 'hold' }

export type StubCall = {
  readonly method: string | undefined
  readonly path: string | undefined
  readonly authorization: string | undefined
  readonly body: unknown
}

export type SentenceFeedbackStub = {
  readonly url: string
  readonly calls: ReadonlyArray<StubCall>
  readonly replyWith: (reply: StubReply) => void
  readonly nextAbandonedCall: () => Promise<void>
  readonly close: () => Promise<void>
}

export const stubToken = 'stub-token-0123456789abcdef'

export const naturalReply: StubReply = {
  kind: 'answer',
  status: 200,
  body: {
    kind: 'natural',
    correction: null,
    modelId: 'openai/gpt-oss-120b',
    promptId: 'sentence-feedback-1',
    servedModel: 'openai/gpt-oss-120b',
    promptTokens: 380,
    cachedTokens: 256,
    completionTokens: 64,
  },
}

const bodyOf = async (request: IncomingMessage): Promise<unknown> => {
  const chunks: Array<Buffer> = []
  for await (const chunk of request) {
    chunks.push(Buffer.from(chunk))
  }
  const text = Buffer.concat(chunks).toString('utf8')
  return text === '' ? undefined : JSON.parse(text)
}

const answer = (response: ServerResponse, reply: StubReply): void => {
  if (reply.kind === 'hold') {
    return
  }
  response.writeHead(reply.status, { 'content-type': 'application/json' })
  if (reply.kind === 'stall') {
    response.write('{')
    return
  }
  response.end(reply.kind === 'text' ? reply.text : JSON.stringify(reply.body))
}

export const startSentenceFeedbackStub = async (): Promise<SentenceFeedbackStub> => {
  const calls: Array<StubCall> = []
  const abandonments = new EventEmitter()
  let reply: StubReply = naturalReply
  const server: Server = createServer(async (request, response) => {
    response.on('close', () => {
      if (!response.writableEnded) {
        abandonments.emit('abandoned')
      }
    })
    calls.push({
      method: request.method,
      path: request.url,
      authorization: request.headers.authorization,
      body: await bodyOf(request),
    })
    answer(response, reply)
  })
  await new Promise<void>((listening) => server.listen(0, '127.0.0.1', listening))
  const { port } = server.address() as AddressInfo
  return {
    url: `http://127.0.0.1:${port}`,
    calls,
    replyWith: (next) => {
      reply = next
    },
    nextAbandonedCall: async () => {
      await once(abandonments, 'abandoned')
    },
    close: async () => {
      server.closeAllConnections()
      await new Promise<void>((closed) => server.close(() => closed()))
    },
  }
}
