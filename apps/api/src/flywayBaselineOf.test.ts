import { describe, expect, it } from 'vitest'
import { flywayBaselineOf } from './flywayBaselineOf'

describe('flywayBaselineOf', () => {
  it('drops the two psql commands of a dump, whose key changes on every run', () => {
    const dump = [
      '-- PostgreSQL database dump',
      '\\restrict x7Kq',
      'CREATE TABLE public.players ();',
      '\\unrestrict x7Kq',
      '',
    ].join('\n')

    expect(flywayBaselineOf(dump)).toBe(
      '-- PostgreSQL database dump\nCREATE TABLE public.players ();\n',
    )
  })
})
