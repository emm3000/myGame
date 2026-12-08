import { describe, expect, it } from 'vitest'
import { CloseReportSchema } from '../index'

describe('CloseReportSchema', () => {
  it('parses the readAt of the Report the player saw', () => {
    const readAt = '2026-11-10T09:00:00.123Z'

    expect(CloseReportSchema.parse({ readAt })).toEqual({ readAt })
  })

  it('parses a close with no readAt', () => {
    expect(CloseReportSchema.parse({})).toEqual({})
  })

  it('rejects a readAt that is no instant', () => {
    expect(CloseReportSchema.safeParse({ readAt: 'yesterday' }).success).toBe(false)
  })
})
