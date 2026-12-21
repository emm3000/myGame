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
    '/lessons/{lessonId}': { get: { responses: { 200: {}, 404: {} } } },
    '/reviews/{wordId}/hint': { post: { responses: { 200: {}, 400: {}, 409: {} } } },
    '/reviews/{wordId}/answer': { post: { responses: { 200: {}, 400: {}, 409: {} } } },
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

  it('names the operation with a parameter and the status its record lacks', () => {
    const records = {
      postReviewsWordIdAnswer: [
        sittingOf(
          ['POST', '/reviews/lesson-1-2/answer', 200],
          ['POST', '/reviews/no-such-word/answer', 409],
        ),
      ],
    }

    expect(missingStatusesOf(records, document)).toEqual(['POST /reviews/{wordId}/answer 400'])
  })

  it.each(['/lessons', '/lessons/', '/lessons/lesson-1/words'])(
    'does not count a request to %s for /lessons/{lessonId}',
    (path) => {
      const records = {
        getLessonsLessonId: [sittingOf(['GET', '/lessons/lesson-1', 200], ['GET', path, 404])],
      }

      expect(missingStatusesOf(records, document)).toEqual(['GET /lessons/{lessonId} 404'])
    },
  )

  it('counts a request whose path carries a query string', () => {
    const records = {
      getLessonsLessonId: [
        sittingOf(
          ['GET', '/lessons/lesson-1', 200],
          ['GET', '/lessons/no-such-lesson?from=/a', 404],
        ),
      ],
      postAuthSignOut: [
        sittingOf(['POST', '/auth/sign-out?all=true', 204], ['POST', '/auth/sign-out', 401]),
      ],
    }

    expect(missingStatusesOf(records, document)).toEqual([])
  })

  it('does not count a request whose path normalizes to one the operation does not serve', () => {
    const records = {
      getLessonsLessonId: [
        sittingOf(['GET', '/lessons/lesson-1', 200], ['GET', '/lessons/%2e', 404]),
      ],
    }

    expect(missingStatusesOf(records, document)).toEqual(['GET /lessons/{lessonId} 404'])
  })

  it('excuses the 400 of the hint, which no request reaches', () => {
    const records = {
      postReviewsWordIdHint: [
        sittingOf(
          ['POST', '/reviews/lesson-1-2/hint', 200],
          ['POST', '/reviews/lesson-1-2/hint', 409],
        ),
      ],
    }

    expect(missingStatusesOf(records, document)).toEqual([])
  })

  it('excuses no other status of the hint', () => {
    const records = {
      postReviewsWordIdHint: [sittingOf(['POST', '/reviews/lesson-1-2/hint', 200])],
    }

    expect(missingStatusesOf(records, document)).toEqual(['POST /reviews/{wordId}/hint 409'])
  })

  it('refuses a record that holds the 400 of the hint, whichever route it was recorded for', () => {
    const records = {
      postAuthSignOut: [
        sittingOf(
          ['POST', '/auth/sign-out', 204],
          ['POST', '/auth/sign-out', 401],
          ['POST', '/reviews/lesson-1-2/hint', 400],
        ),
      ],
    }

    expect(() => missingStatusesOf(records, document)).toThrow(
      'the record holds POST /reviews/{wordId}/hint 400, which the check names as unreachable',
    )
  })

  it('refuses a route that names no operation of the document', () => {
    expect(() => missingStatusesOf({ postAuthSignout: [] }, document)).toThrow(
      'postAuthSignout names no operation of openapi.json',
    )
  })
})
