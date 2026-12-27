import { cpSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { type AccountToken, err, Instant, MemoryCard, ok, type PlayerId } from '@mygame/domain'
import { Client } from 'pg'
import { afterAll, beforeAll, describe, expect, it } from 'vitest'
import {
  startSentenceFeedbackStub,
  stubToken,
} from '#learning/infrastructure/ai/sentenceFeedbackStub.testSupport'
import { apiPackagePath } from './apiPackagePath.testSupport'
import { type ComposedServer, composeServer } from './composeServer'
import { serviceEnvironment } from './composeServer.testSupport'
import { truncatePlayerTables } from './truncatePlayerTables.testSupport'

const contentDirectory = apiPackagePath('content/')

const unusedDatabaseUrl = 'postgres://composer@localhost:5432/unused'

const composableEnvironment: NodeJS.ProcessEnv = {
  DATABASE_URL: unusedDatabaseUrl,
  ...serviceEnvironment,
}

const environmentWithout = (name: string): NodeJS.ProcessEnv =>
  Object.fromEntries(Object.entries(composableEnvironment).filter(([key]) => key !== name))

const temporaryDirectory = (): string => mkdtempSync(join(tmpdir(), 'mygame-content-'))

const minimalContentDirectory = (): string => {
  const directory = temporaryDirectory()
  cpSync(join(contentDirectory, 'lessons'), join(directory, 'lessons'), { recursive: true })
  cpSync(join(contentDirectory, 'calls'), join(directory, 'calls'), { recursive: true })
  return directory
}

const contentCopyWithTruncatedLexicon = (): string => {
  const directory = temporaryDirectory()
  cpSync(contentDirectory, directory, { recursive: true })
  const lexiconFile = join(directory, 'lessons', 'words.json')
  const lexicon = readFileSync(lexiconFile, 'utf8')
  writeFileSync(lexiconFile, lexicon.slice(0, lexicon.length / 2))
  return directory
}

const removeDirectory = (directory: string): void => {
  rmSync(directory, { recursive: true, force: true })
}

describe('composeServer', () => {
  let fixtureDirectory = ''

  beforeAll(() => {
    fixtureDirectory = minimalContentDirectory()
  })

  afterAll(() => {
    removeDirectory(fixtureDirectory)
  })

  it('fails start-up on a malformed lexicon', () => {
    const malformedDirectory = contentCopyWithTruncatedLexicon()

    try {
      expect(() => composeServer(composableEnvironment, malformedDirectory)).toThrow('words.json')
    } finally {
      removeDirectory(malformedDirectory)
    }
  })

  it('reads lesson 1 from the content folder at start-up', async () => {
    const server = composeServer(composableEnvironment, fixtureDirectory)

    expect(server.lessons.lessonOf('lesson-1')?.words).toHaveLength(5)
    await server.close()
  })

  it('refuses to compose without DATABASE_URL', () => {
    expect(() => composeServer(environmentWithout('DATABASE_URL'), fixtureDirectory)).toThrow(
      'DATABASE_URL',
    )
  })

  it('marks the session cookie Secure unless SESSION_COOKIE_SECURE is false', async () => {
    const server = composeServer(composableEnvironment, fixtureDirectory)

    expect(server.isSessionCookieSecure).toBe(true)
    await server.close()
  })

  it('drops the Secure flag when SESSION_COOKIE_SECURE is false', async () => {
    const server = composeServer(
      { ...composableEnvironment, SESSION_COOKIE_SECURE: 'false' },
      fixtureDirectory,
    )

    expect(server.isSessionCookieSecure).toBe(false)
    await server.close()
  })

  it('refuses to compose with a SESSION_COOKIE_SECURE other than true or false', () => {
    expect(() =>
      composeServer({ ...composableEnvironment, SESSION_COOKIE_SECURE: 'yes' }, fixtureDirectory),
    ).toThrow('SESSION_COOKIE_SECURE')
  })

  it('refuses to compose without SMTP_URL', () => {
    expect(() => composeServer(environmentWithout('SMTP_URL'), fixtureDirectory)).toThrow(
      'SMTP_URL',
    )
  })

  it('refuses an SMTP_URL that is not smtp or smtps', () => {
    expect(() =>
      composeServer(
        { ...composableEnvironment, SMTP_URL: 'http://127.0.0.1:1025' },
        fixtureDirectory,
      ),
    ).toThrow('SMTP_URL')
  })

  it('refuses to compose without MAIL_FROM', () => {
    expect(() => composeServer(environmentWithout('MAIL_FROM'), fixtureDirectory)).toThrow(
      'MAIL_FROM',
    )
  })

  it("asks for a caller's line at AI_SERVICE_URL with AI_SERVICE_TOKEN", async () => {
    const stub = await startSentenceFeedbackStub()
    const server = composeServer(
      { ...composableEnvironment, AI_SERVICE_URL: stub.url, AI_SERVICE_TOKEN: stubToken },
      fixtureDirectory,
    )

    await server.callerLines.ask({
      storyId: 'the-demo-moved',
      phrases: [],
      unsaid: [],
      exchanges: [],
      reply: 'Give me an hour.',
      isLast: false,
    })
    await server.close()
    await stub.close()

    expect(stub.calls.map(({ path, authorization }) => ({ path, authorization }))).toEqual([
      { path: '/call-line', authorization: `Bearer ${stubToken}` },
    ])
  })

  it('refuses to compose without AI_SERVICE_URL', () => {
    expect(() => composeServer(environmentWithout('AI_SERVICE_URL'), fixtureDirectory)).toThrow(
      'AI_SERVICE_URL',
    )
  })

  it('refuses an AI_SERVICE_URL that is not http or https', () => {
    expect(() =>
      composeServer(
        { ...composableEnvironment, AI_SERVICE_URL: 'smtp://127.0.0.1:1025' },
        fixtureDirectory,
      ),
    ).toThrow('AI_SERVICE_URL')
  })

  it('refuses to compose without AI_SERVICE_TOKEN', () => {
    expect(() => composeServer(environmentWithout('AI_SERVICE_TOKEN'), fixtureDirectory)).toThrow(
      'AI_SERVICE_TOKEN',
    )
  })

  it('refuses to compose without WEB_URL', () => {
    expect(() => composeServer(environmentWithout('WEB_URL'), fixtureDirectory)).toThrow('WEB_URL')
  })

  it('refuses a WEB_URL that is not http or https', () => {
    expect(() =>
      composeServer(
        { ...composableEnvironment, WEB_URL: 'ftp://localhost:3259' },
        fixtureDirectory,
      ),
    ).toThrow('WEB_URL')
  })

  it('exposes the web origin WEB_URL names', async () => {
    const server = composeServer(
      { ...composableEnvironment, WEB_URL: 'https://mygame.example' },
      fixtureDirectory,
    )

    expect(server.webUrl).toBe('https://mygame.example')
    await server.close()
  })

  it('drops the trailing slash of WEB_URL so a link never doubles it', async () => {
    const server = composeServer(
      { ...composableEnvironment, WEB_URL: 'https://mygame.example/' },
      fixtureDirectory,
    )

    expect(server.webUrl).toBe('https://mygame.example')
    await server.close()
  })

  it('answers failed from an unreachable SMTP_URL', async () => {
    const server = composeServer(composableEnvironment, fixtureDirectory)

    const delivery = await server.mailer.send({
      to: 'aldonza@example.com',
      subject: 'Confirma tu correo',
      text: 'Sigue este enlace.',
    })

    expect(delivery).toBe('failed')
    await server.close()
  })
})

function databaseUrl(): string {
  const url = process.env.DATABASE_URL
  if (!url) {
    throw new Error('DATABASE_URL is not set')
  }
  return url
}

const registeredAt = Instant.fromEpochMilliseconds(Date.parse('2026-09-22T08:00:00Z'))
const ana: PlayerId = '00000000-0000-4000-8000-000000000001'

const registerAna = async (): Promise<void> => {
  const client = new Client({ connectionString: databaseUrl() })
  await client.connect()
  try {
    await client.query(truncatePlayerTables)
    await client.query(
      "INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ($1, 'ana@example.com', 'argon2id-hash', $2, 'es')",
      [ana, new Date('2026-09-22T08:00:00Z')],
    )
  } finally {
    await client.end()
  }
}

describe('an account transaction from the composed server', () => {
  let server: ComposedServer

  beforeAll(() => {
    server = composeServer({ DATABASE_URL: databaseUrl(), ...serviceEnvironment }, contentDirectory)
  })

  afterAll(async () => {
    await server.close()
  })

  it('forgets a token issued in a refused transaction', async () => {
    await registerAna()
    const verifyLink: AccountToken = {
      token: 'refused-verify-link-token',
      playerId: ana,
      kind: 'verify',
      expiresAt: Instant.fromEpochMilliseconds(Date.parse('2026-09-23T08:00:00Z')),
    }

    await server.unitOfWork.transact(async ({ accountTokens }) => {
      await accountTokens.issue(verifyLink, registeredAt)
      return err('refused')
    })

    const redeemed = await server.unitOfWork.transact(async ({ accountTokens }) =>
      ok(await accountTokens.redeem(verifyLink.token, 'verify', registeredAt)),
    )
    expect(redeemed).toEqual(ok(undefined))
  })
})

describe('a review transaction from the composed server', () => {
  let server: ComposedServer

  beforeAll(() => {
    server = composeServer({ DATABASE_URL: databaseUrl(), ...serviceEnvironment }, contentDirectory)
  })

  afterAll(async () => {
    await server.close()
  })

  it('forgets the card and the pending review a refused transaction wrote', async () => {
    await registerAna()

    await server.unitOfWork.transact(async ({ cards, pendingReviews }) => {
      await cards.save(ana, { wordId: 'school', card: MemoryCard.entered(registeredAt) })
      await pendingReviews.save(ana, 'school', {
        hintShown: true,
        nearMissAnswer: null,
        shownFrame: null,
        typedSentence: null,
      })
      return err('refused')
    })

    const kept = await server.unitOfWork.transact(async ({ cards, pendingReviews }) =>
      ok({
        cards: await cards.cardsOf(ana),
        pending: await pendingReviews.pendingReviewOf(ana, 'school'),
      }),
    )
    expect(kept).toEqual(ok({ cards: ok([]), pending: undefined }))
  })
})
