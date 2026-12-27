import type { OpenAPIHono } from '@hono/zod-openapi'
import type {
  CallerLineService,
  Calls,
  CardReader,
  FeedbackRequests,
  LearnerReader,
  LearnerWordsReader,
  LessonLibrary,
} from '@mygame/domain'
import {
  type Accounts,
  type AfterResponse,
  type AfterResponseDrain,
  type ChromeProgressReader,
  type Clock,
  defaultMemoryTerms,
  type FailureSink,
  type IdGenerator,
  type MailCopy,
  type Mailer,
  type MemoryTerms,
  type PasswordHasher,
  type RandomSource,
  type SentenceFeedbackService,
  type Sessions,
  type SessionTokens,
  type Story,
  type UnitOfWork,
} from '@mygame/domain'
import { waitUntil } from '@vercel/functions'
import { CatalogMailCopy } from '#account/infrastructure/catalog/CatalogMailCopy'
import { DrizzleAccounts } from '#account/infrastructure/persistence/DrizzleAccounts'
import { DrizzleChromeProgressReader } from '#account/infrastructure/persistence/DrizzleChromeProgressReader'
import { DrizzleSessions } from '#account/infrastructure/persistence/DrizzleSessions'
import { SmtpMailer } from '#account/infrastructure/smtp/SmtpMailer'
import { Argon2PasswordHasher } from '#account/infrastructure/system/Argon2PasswordHasher'
import { CryptoSessionTokens } from '#account/infrastructure/system/CryptoSessionTokens'
import { readJsonLessonLibrary } from '#content/infrastructure/json/readJsonLessonLibrary'
import { readStoryFile } from '#content/infrastructure/json/readStoryFile'
import { AiServiceClient } from '#learning/infrastructure/ai/AiServiceClient'
import { HttpCallerLineService } from '#learning/infrastructure/ai/HttpCallerLineService'
import { HttpSentenceFeedbackService } from '#learning/infrastructure/ai/HttpSentenceFeedbackService'
import { DrizzleCalls } from '#learning/infrastructure/persistence/DrizzleCalls'
import { DrizzleCardRepository } from '#learning/infrastructure/persistence/DrizzleCardRepository'
import { DrizzleFeedbackRequests } from '#learning/infrastructure/persistence/DrizzleFeedbackRequests'
import { DrizzleLearnerReader } from '#learning/infrastructure/persistence/DrizzleLearnerReader'
import { DrizzleLearnerWordsReader } from '#learning/infrastructure/persistence/DrizzleLearnerWordsReader'
import { connectPostgres } from '#platform/infrastructure/persistence/connectPostgres'
import { DrizzleUnitOfWork } from '#platform/infrastructure/persistence/DrizzleUnitOfWork'
import { CryptoIdGenerator } from '#platform/infrastructure/system/CryptoIdGenerator'
import { CryptoRandomSource } from '#platform/infrastructure/system/CryptoRandomSource'
import { SystemClock } from '#platform/infrastructure/system/SystemClock'
import { VercelAfterResponse } from '#platform/infrastructure/vercel/VercelAfterResponse'
import { createApp } from './app'
import { type ComposedStores, composeStores } from './composeStores'

const isSessionCookieSecureFrom = (flag: string | undefined): boolean => {
  if (flag === undefined || flag === 'true') {
    return true
  }
  if (flag === 'false') {
    return false
  }
  throw new Error(`SESSION_COOKIE_SECURE must be true or false, got ${flag}`)
}

const urlWithProtocol = (
  name: string,
  value: string | undefined,
  protocols: ReadonlyArray<string>,
): string => {
  if (!value) {
    throw new Error(`${name} is not set`)
  }
  const protocol = URL.canParse(value) ? new URL(value).protocol : undefined
  if (protocol === undefined || !protocols.includes(protocol)) {
    throw new Error(`${name} must be a ${protocols.join(' or ')} URL, got ${value}`)
  }
  return value
}

const standardErrorSink: FailureSink = {
  // biome-ignore lint/suspicious/noConsole: the composition root binds the failure sink to the process's standard error
  write: (line) => console.error(line),
}

type MailSettings = {
  readonly mailer: Mailer
  readonly mailCopy: MailCopy
  readonly webUrl: string
}

const mailSettingsFrom = (environment: NodeJS.ProcessEnv): MailSettings => {
  const smtpUrl = urlWithProtocol('SMTP_URL', environment.SMTP_URL, ['smtp:', 'smtps:'])
  const sender = environment.MAIL_FROM
  if (!sender) {
    throw new Error('MAIL_FROM is not set')
  }
  return {
    mailer: new SmtpMailer(smtpUrl, sender),
    mailCopy: new CatalogMailCopy(),
    webUrl: urlWithProtocol('WEB_URL', environment.WEB_URL, ['http:', 'https:']).replace(/\/$/, ''),
  }
}

const AI_SERVICE_WAIT_MILLISECONDS = 20_000

const aiServiceFrom = (environment: NodeJS.ProcessEnv): AiServiceClient => {
  const serviceUrl = urlWithProtocol('AI_SERVICE_URL', environment.AI_SERVICE_URL, [
    'http:',
    'https:',
  ])
  const token = environment.AI_SERVICE_TOKEN
  if (!token) {
    throw new Error('AI_SERVICE_TOKEN is not set')
  }
  return new AiServiceClient(serviceUrl, token, AI_SERVICE_WAIT_MILLISECONDS)
}

export type ComposedServer = MailSettings & {
  readonly fetch: OpenAPIHono['fetch']
  readonly lessons: LessonLibrary
  readonly story: Story
  readonly memoryTerms: MemoryTerms
  readonly clock: Clock
  readonly ids: IdGenerator
  readonly random: RandomSource
  readonly learners: LearnerReader
  readonly learnerWords: LearnerWordsReader
  readonly cards: CardReader
  readonly accounts: Accounts
  readonly sessions: Sessions
  readonly chromeProgress: ChromeProgressReader
  readonly feedbackRequests: FeedbackRequests
  readonly calls: Calls
  readonly sentenceFeedback: SentenceFeedbackService
  readonly callerLines: CallerLineService
  readonly passwords: PasswordHasher
  readonly sessionTokens: SessionTokens
  readonly unitOfWork: UnitOfWork<ComposedStores>
  readonly isSessionCookieSecure: boolean
  readonly failureSink: FailureSink
  readonly afterResponse: AfterResponse & AfterResponseDrain
  readonly close: () => Promise<void>
}

export function composeServer(
  environment: NodeJS.ProcessEnv,
  contentDirectory: string,
): ComposedServer {
  const databaseUrl = environment.DATABASE_URL
  if (!databaseUrl) {
    throw new Error('DATABASE_URL is not set')
  }
  const isSessionCookieSecure = isSessionCookieSecureFrom(environment.SESSION_COOKIE_SECURE)
  const mail = mailSettingsFrom(environment)
  const aiService = aiServiceFrom(environment)
  const { database, close } = connectPostgres(databaseUrl)
  const lessons = readJsonLessonLibrary(contentDirectory)
  const dependencies = {
    lessons,
    story: readStoryFile(contentDirectory),
    memoryTerms: defaultMemoryTerms,
    clock: new SystemClock(),
    ids: new CryptoIdGenerator(),
    random: new CryptoRandomSource(),
    accounts: new DrizzleAccounts(database),
    sessions: new DrizzleSessions(database),
    chromeProgress: new DrizzleChromeProgressReader(database),
    feedbackRequests: new DrizzleFeedbackRequests(database),
    calls: new DrizzleCalls(database),
    sentenceFeedback: new HttpSentenceFeedbackService(aiService),
    callerLines: new HttpCallerLineService(aiService),
    passwords: new Argon2PasswordHasher(),
    sessionTokens: new CryptoSessionTokens(),
    unitOfWork: new DrizzleUnitOfWork(database, composeStores),
    learners: new DrizzleLearnerReader(database),
    learnerWords: new DrizzleLearnerWordsReader(database),
    cards: new DrizzleCardRepository(database),
    isSessionCookieSecure,
    failureSink: standardErrorSink,
    afterResponse: new VercelAfterResponse(waitUntil, standardErrorSink),
    ...mail,
  }
  return {
    ...dependencies,
    fetch: createApp(dependencies).fetch,
    close,
  }
}
