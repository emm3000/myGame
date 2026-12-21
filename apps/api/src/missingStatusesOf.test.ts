import { describe, expect, it } from 'vitest'
import { missingStatusesOf } from './missingStatusesOf'
import type { RecordedSitting } from './recordSittings'

const sittingOf = (
  ...answers: ReadonlyArray<readonly [method: string, path: string, status: number]>
): RecordedSitting => ({
  instant: '2026-12-20T08:00:00Z',
  seeds: [],
  exchanges: answers.map(([method, path, status]) => ({
    request: { method, path, headers: {} },
    answer: { status, setCookies: [], body: '' },
  })),
})

const document = {
  paths: {
    '/auth/sign-out': { post: { responses: { 204: {}, 401: {} } } },
    '/lessons/{lessonId}': { get: { responses: { 200: {} } } },
  },
}

describe('missingStatusesOf', () => {
  it('names the operation and the status its record lacks', () => {
    const records = { postAuthSignOut: [sittingOf(['POST', '/auth/sign-out', 204])] }

    expect(missingStatusesOf(records, document)).toEqual(['POST /auth/sign-out 401'])
  })

  it('finds nothing missing when the sittings of a route answer every status between them', () => {
    const records = {
      postAuthSignOut: [
        sittingOf(['POST', '/auth/sign-out', 204]),
        sittingOf(['POST', '/auth/sign-out', 401]),
      ],
    }

    expect(missingStatusesOf(records, document)).toEqual([])
  })

  it('counts no answer of another operation', () => {
    const records = {
      postAuthSignOut: [
        sittingOf(
          ['POST', '/auth/sign-out', 204],
          ['GET', '/auth/sign-out', 401],
          ['POST', '/auth/sign-out/all', 401],
        ),
      ],
    }

    expect(missingStatusesOf(records, document)).toEqual(['POST /auth/sign-out 401'])
  })

  it('matches a path parameter with the one segment a request sent', () => {
    const records = { getLessonsLessonId: [sittingOf(['GET', '/lessons/lesson-1', 200])] }

    expect(missingStatusesOf(records, document)).toEqual([])
  })

  it('refuses a route that names no operation of the document', () => {
    expect(() => missingStatusesOf({ postAuthSignout: [] }, document)).toThrow(
      'postAuthSignout names no operation of openapi.json',
    )
  })
})
