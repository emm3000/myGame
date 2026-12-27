import { type LearnerOverview, LearnerOverviewSchema, PlayerSchema } from '@mygame/contracts'
import { type Clock, Instant, type LessonLibrary } from '@mygame/domain'
import { Client } from 'pg'
import { assert } from 'vitest'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import type { createApp } from '#app'
import { type ComposedServer, composeServer } from '#composeServer'
import { serviceEnvironment } from '#composeServer.testSupport'

const contentDirectory = apiPackagePath('content/')

const millisecondsPerMinute = 60_000

const signedUpAt = Date.parse('2026-11-05T08:00:00Z')

export type MovableClock = Clock & { readonly advanceMinutes: (minutes: number) => void }

export const movableClock = (): MovableClock => {
  let current = Instant.fromEpochMilliseconds(signedUpAt)
  return {
    now: () => current,
    advanceMinutes: (minutes) => {
      current = Instant.fromEpochMilliseconds(
        current.epochMilliseconds + minutes * millisecondsPerMinute,
      )
    },
  }
}

export function databaseUrl(): string {
  const url = process.env.DATABASE_URL
  if (!url) {
    throw new Error('DATABASE_URL is not set')
  }
  return url
}

export const runSql = async (statement: string): Promise<void> => {
  const client = new Client({ connectionString: databaseUrl() })
  await client.connect()
  try {
    await client.query(statement)
  } finally {
    await client.end()
  }
}

const sessionCookieOf = (response: Response): string => {
  const [pair = ''] = (response.headers.get('set-cookie') ?? '').split(';')
  return pair
}

export const jsonRequest = (method: string, cookie: string, body: unknown): RequestInit => ({
  method,
  headers: { cookie, 'content-type': 'application/json' },
  body: JSON.stringify(body),
})

const delegatingTo = (lessons: LessonLibrary): LessonLibrary => ({
  lessonOf: (lessonId) => lessons.lessonOf(lessonId),
  lessonOfWord: (wordId) => lessons.lessonOfWord(wordId),
  isHeadword: (word) => lessons.isHeadword(word),
  bandOfLesson: (lessonId) => lessons.bandOfLesson(lessonId),
  wordsOfBand: (band) => lessons.wordsOfBand(band),
  hasLessons: (band) => lessons.hasLessons(band),
  placementWordsOf: (band) => lessons.placementWordsOf(band),
  lessons: () => lessons.lessons(),
  chromeLessons: () => lessons.chromeLessons(),
  frameTokensOf: (wordId, frame) => lessons.frameTokensOf(wordId, frame),
  answerFormsOf: (wordId) => lessons.answerFormsOf(wordId),
  texts: () => lessons.texts(),
  textTokensOf: (textId, passage) => lessons.textTokensOf(textId, passage),
  keepGoingTerms: () => lessons.keepGoingTerms(),
  keptSecondsBeforeDue: () => lessons.keptSecondsBeforeDue(),
  wordsToWorkOnTerms: () => lessons.wordsToWorkOnTerms(),
  feedbackBudget: () => lessons.feedbackBudget(),
  callBudget: () => lessons.callBudget(),
})

export const withNoLessons = (lessons: LessonLibrary): LessonLibrary => ({
  ...delegatingTo(lessons),
  lessons: () => [],
  chromeLessons: () => [],
})

export const withCopiesOfFirstText = (lessons: LessonLibrary, count: number): LessonLibrary => {
  const [first] = lessons.texts()
  assert(first !== undefined)
  return {
    ...delegatingTo(lessons),
    texts: () =>
      Array.from({ length: count }, (_, index) => ({ ...first, id: `text-${index + 1}` })),
    textTokensOf: (_, passage) => lessons.textTokensOf(first.id, passage),
  }
}

export type LearnerApp = ReturnType<typeof createApp>

export const learnerServer = (): ComposedServer =>
  composeServer({ DATABASE_URL: databaseUrl(), ...serviceEnvironment }, contentDirectory)

export const learnerOf = async (response: Response): Promise<LearnerOverview> =>
  LearnerOverviewSchema.parse(await response.json())

export type LearnerRequests = {
  readonly signUp: (email: string) => Promise<string>
  readonly readLearner: (cookie: string) => Promise<Response>
  readonly startLesson: (cookie: string, lessonId: string) => Promise<Response>
}

export const learnerRequests = (appOf: () => LearnerApp): LearnerRequests => {
  const signUp = async (email: string): Promise<string> => {
    const response = await appOf().request('/auth/sign-up', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ email, password: 'hierro-y-lana', scaffold: 'es' }),
    })
    PlayerSchema.parse(await response.json())
    return sessionCookieOf(response)
  }

  const readLearner = (cookie: string): Promise<Response> =>
    Promise.resolve(appOf().request('/learner', { headers: { cookie } }))

  const startLesson = (cookie: string, lessonId: string): Promise<Response> =>
    Promise.resolve(appOf().request('/lessons', jsonRequest('POST', cookie, { lessonId })))

  return { signUp, readLearner, startLesson }
}
