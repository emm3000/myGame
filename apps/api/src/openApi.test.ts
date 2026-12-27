import { readFileSync } from 'node:fs'
import { afterAll, beforeAll, describe, expect, it } from 'vitest'
import { apiPackagePath } from './apiPackagePath.testSupport'
import { createApp } from './app'
import { type ComposedServer, composeServer } from './composeServer'
import { serviceEnvironment } from './composeServer.testSupport'

const contentDirectory = apiPackagePath('content/')

function databaseUrl(): string {
  const url = process.env.DATABASE_URL
  if (!url) {
    throw new Error('DATABASE_URL is not set')
  }
  return url
}

const committedDocument = (): unknown =>
  JSON.parse(readFileSync(apiPackagePath('openapi.json'), 'utf8'))

const jsonOf = (component: string): object => ({
  content: { 'application/json': { schema: { $ref: `#/components/schemas/${component}` } } },
})

const refusal = jsonOf('ApiError')

const bodiless = { description: expect.any(String) }

const discriminatedBy = (propertyName: string, components: Record<string, string>): object => ({
  discriminator: {
    propertyName,
    mapping: Object.fromEntries(
      Object.entries(components).map(([value, component]) => [
        value,
        `#/components/schemas/${component}`,
      ]),
    ),
  },
})

const isWholeNumberLiteralTypedAsNumber = (node: Record<string, unknown>): boolean =>
  node.type === 'number' &&
  Array.isArray(node.enum) &&
  node.enum.every((literal) => Number.isInteger(literal))

const wholeNumberLiteralsTypedAsNumber = (node: unknown, path = '#'): ReadonlyArray<string> => {
  if (typeof node !== 'object' || node === null) {
    return []
  }
  const here = isWholeNumberLiteralTypedAsNumber(node as Record<string, unknown>) ? [path] : []
  return [
    ...here,
    ...Object.entries(node).flatMap(([key, child]) =>
      wholeNumberLiteralsTypedAsNumber(child, `${path}/${key}`),
    ),
  ]
}

const optionalPropertiesOf = (node: unknown, path = '#'): ReadonlyArray<string> => {
  if (typeof node !== 'object' || node === null) {
    return []
  }
  const { properties, required } = node as Record<string, unknown>
  const requiredKeys = Array.isArray(required) ? required : []
  const propertyKeys =
    typeof properties === 'object' && properties !== null ? Object.keys(properties) : []
  return [
    ...propertyKeys
      .filter((key) => !requiredKeys.includes(key))
      .map((key) => `${path}/properties/${key}`),
    ...Object.entries(node).flatMap(([key, child]) =>
      optionalPropertiesOf(child, `${path}/${key}`),
    ),
  ]
}

describe('the OpenAPI document', () => {
  let server: ComposedServer

  beforeAll(() => {
    server = composeServer({ DATABASE_URL: databaseUrl(), ...serviceEnvironment }, contentDirectory)
  })

  afterAll(async () => {
    await server.close()
  })

  const servedDocument = async (): Promise<Response> => createApp(server).request('/openapi.json')

  it('serves the OpenAPI document', async () => {
    const response = await servedDocument()

    expect(response.status).toBe(200)
    expect(await response.json()).toMatchObject({
      openapi: '3.0.0',
      info: { title: 'myGame api' },
    })
  })

  it('declares every account route', async () => {
    const document = await (await servedDocument()).json()

    expect(document).toMatchObject({
      paths: {
        '/auth/sign-up': {
          post: {
            requestBody: jsonOf('SignUpRequest'),
            responses: { 201: jsonOf('Player'), 400: refusal, 409: refusal },
          },
        },
        '/auth/sign-in': {
          post: {
            requestBody: jsonOf('SignInRequest'),
            responses: { 200: jsonOf('Player'), 401: refusal },
          },
        },
        '/auth/sign-up/native': {
          post: {
            requestBody: jsonOf('SignUpRequest'),
            responses: { 201: jsonOf('NativeSession'), 400: refusal, 409: refusal },
          },
        },
        '/auth/sign-in/native': {
          post: {
            requestBody: jsonOf('SignInRequest'),
            responses: { 200: jsonOf('NativeSession'), 401: refusal },
          },
        },
        '/auth/sign-out': { post: { responses: { 204: bodiless, 401: bodiless } } },
        '/auth/session': { get: { responses: { 200: jsonOf('Player'), 401: bodiless } } },
        '/auth/verify-email': {
          post: {
            requestBody: jsonOf('VerifyEmailRequest'),
            responses: { 204: bodiless, 400: refusal },
          },
        },
        '/auth/verify-email/resend': {
          post: { responses: { 204: bodiless, 401: bodiless, 503: refusal } },
        },
        '/auth/forgot-password': {
          post: {
            requestBody: jsonOf('ForgotPasswordRequest'),
            responses: { 202: bodiless, 400: bodiless },
          },
        },
        '/auth/reset-password': {
          post: {
            requestBody: jsonOf('ResetPasswordRequest'),
            responses: { 204: bodiless, 400: refusal },
          },
        },
      },
    })
  })

  it('declares every whole-number literal as an integer', async () => {
    const document = await (await servedDocument()).json()

    expect(wholeNumberLiteralsTypedAsNumber(document)).toEqual([])
  })

  it('requires every key of every object of the committed document, an enum-keyed record included, but the frame of a correct or a wrong verdict', () => {
    expect(optionalPropertiesOf(committedDocument())).toEqual([
      '#/components/schemas/CorrectVerdict/properties/frame',
      '#/components/schemas/WrongVerdict/properties/frame',
    ])
  })

  it('names the discriminator of every union in the learner overview and the reviews', async () => {
    const document = await (await servedDocument()).json()

    expect(document).toMatchObject({
      components: {
        schemas: {
          LearnerNextStep: discriminatedBy('kind', {
            reviews: 'LearnerReviewsStep',
            lessonToStudy: 'LearnerLessonToStudyStep',
            caughtUp: 'LearnerCaughtUpStep',
          }),
          DueReview: discriminatedBy('mode', {
            recognition: 'RecognitionReview',
            recall: 'RecallReview',
            sentence: 'SentenceReview',
          }),
          ReviewVerdict: discriminatedBy('kind', {
            nearMiss: 'NearMissVerdict',
            comparison: 'ComparisonVerdict',
            correct: 'CorrectVerdict',
            close: 'CloseVerdict',
            wrong: 'WrongVerdict',
          }),
        },
      },
    })
  })

  it('names the lesson word, its reading and the text title of the learner read', async () => {
    const document = await (await servedDocument()).json()

    expect(document).toMatchObject({
      components: {
        schemas: {
          LearnerLesson: {
            properties: { words: { items: { $ref: '#/components/schemas/LessonWord' } } },
          },
          LessonWord: {
            properties: {
              reading: {
                allOf: [{ $ref: '#/components/schemas/LessonWordReading' }, { nullable: true }],
              },
            },
          },
          LearnerOverview: {
            properties: { texts: { items: { $ref: '#/components/schemas/TextTitle' } } },
          },
        },
      },
    })
  })

  it("marks the read word in a lesson's reading and leaves a review's and a text's spans unmarked", async () => {
    const document = await (await servedDocument()).json()

    expect(document).toMatchObject({
      components: {
        schemas: {
          LessonWordReading: {
            properties: { frame: { items: { $ref: '#/components/schemas/KeepGoingSpan' } } },
          },
          KeepGoingSpan: { required: ['text', 'support', 'isReadWord'] },
          FrameSpan: { required: ['text', 'support'] },
        },
      },
    })
  })

  it('declares the sentence feedback route and names the discriminator of its answer', async () => {
    const document = await (await servedDocument()).json()

    expect(document).toMatchObject({
      paths: {
        '/sentence-feedback': {
          post: {
            requestBody: jsonOf('SentenceFeedbackRequest'),
            responses: {
              200: jsonOf('SentenceFeedback'),
              409: refusal,
              422: refusal,
              429: refusal,
              503: refusal,
            },
          },
        },
      },
      components: {
        schemas: {
          SentenceFeedback: discriminatedBy('kind', {
            natural: 'NaturalFeedback',
            corrected: 'CorrectedFeedback',
            unclear: 'UnclearFeedback',
          }),
        },
      },
    })
  })

  it('declares the three call routes with every status they answer', async () => {
    const document = await (await servedDocument()).json()

    expect(document).toMatchObject({
      paths: {
        '/calls/offer': {
          get: {
            responses: { 200: jsonOf('CallOffer'), 401: bodiless, 409: refusal, 429: refusal },
          },
        },
        '/calls': {
          post: {
            responses: { 200: jsonOf('AnsweredCall'), 401: bodiless, 409: refusal, 429: refusal },
          },
        },
        '/calls/{callId}/replies': {
          post: {
            requestBody: jsonOf('CallReplyRequest'),
            responses: {
              200: jsonOf('CallProgress'),
              400: bodiless,
              401: bodiless,
              404: refusal,
              409: refusal,
              422: refusal,
              429: refusal,
              503: refusal,
            },
          },
        },
      },
    })
  })

  it('matches the committed OpenAPI document', async () => {
    const served = await (await servedDocument()).json()

    expect(served, 'run pnpm --filter @mygame/api openapi:write').toEqual(committedDocument())
  })
})
