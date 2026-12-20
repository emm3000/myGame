import { describe, expect, it } from 'vitest'
import { recordSittings, type ScriptedSitting } from './recordSittings'

function databaseUrl(): string {
  const url = process.env.DATABASE_URL
  if (!url) {
    throw new Error('DATABASE_URL is not set')
  }
  return url
}

const instant = '2026-12-20T08:00:00Z'

const signUpAsAna = {
  method: 'POST',
  path: '/auth/sign-up',
  headers: { 'content-type': 'application/json' },
  body: '{"email":"ana@example.com","password":"hierro-y-lana","scaffold":"es"}',
}

const anaSignsUp: ScriptedSitting = { instant, seeds: [], exchanges: [signUpAsAna] }

const seededAna =
  "INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('00000000-0000-4000-8000-00000000000a', 'ana@example.com', 'x', '2026-12-19T08:00:00Z', 'es')"

describe('recordSittings', () => {
  it('keeps the request, the status and the body of an exchange', async () => {
    const record = await recordSittings(databaseUrl(), [
      { instant, seeds: [], exchanges: [{ method: 'GET', path: '/health', headers: {} }] },
    ])

    expect(record).toEqual([
      {
        instant,
        seeds: [],
        exchanges: [
          {
            request: { method: 'GET', path: '/health', headers: {} },
            answer: { status: 200, setCookies: [], body: '{"status":"ok"}' },
          },
        ],
      },
    ])
  })

  it('sends a body as the text of the script, broken JSON included', async () => {
    const broken = { ...signUpAsAna, body: '{"email":' }

    const [sitting] = await recordSittings(databaseUrl(), [
      { instant, seeds: [], exchanges: [broken] },
    ])

    expect(sitting?.exchanges[0]?.request).toEqual(broken)
    expect(sitting?.exchanges[0]?.answer.status).toBe(400)
  })

  it('sends the headers of the script', async () => {
    const readSession = {
      method: 'GET',
      path: '/auth/session',
      headers: { cookie: 'session=record-token-1' },
    }

    const [sitting] = await recordSittings(databaseUrl(), [
      { ...anaSignsUp, exchanges: [signUpAsAna, readSession] },
    ])

    expect(sitting?.exchanges[1]?.answer.status).toBe(200)
  })

  it('starts each sitting on an emptied database', async () => {
    const record = await recordSittings(databaseUrl(), [anaSignsUp, anaSignsUp])

    expect(record.map(({ exchanges }) => exchanges[0]?.answer.status)).toEqual([201, 201])
  })

  it('runs the seeds of a sitting before its exchanges', async () => {
    const [sitting] = await recordSittings(databaseUrl(), [{ ...anaSignsUp, seeds: [seededAna] }])

    expect(sitting?.exchanges[0]?.answer.status).toBe(409)
  })

  it('answers every Set-Cookie at the instant of the sitting', async () => {
    const [sitting] = await recordSittings(databaseUrl(), [anaSignsUp])

    expect(sitting?.exchanges[0]?.answer.setCookies).toEqual([
      'session=record-token-1; Max-Age=2592000; Path=/; Expires=Tue, 19 Jan 2027 08:00:00 GMT; HttpOnly; Secure; SameSite=Lax',
    ])
  })

  it('records the same script twice with the same bytes', async () => {
    const first = await recordSittings(databaseUrl(), [anaSignsUp])
    const second = await recordSittings(databaseUrl(), [anaSignsUp])

    expect(JSON.stringify(second)).toBe(JSON.stringify(first))
  })
})
