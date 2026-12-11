import { describe, expect, it } from 'vitest'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import { readGateContent } from '../readGateContent'
import { contentGateFailuresOf } from './contentGateFailuresOf'

describe('the content gate', () => {
  it('passes the shipped content, the first round of ADR 064 included', () => {
    expect(contentGateFailuresOf(readGateContent(apiPackagePath('content/')))).toEqual([])
  })
})
