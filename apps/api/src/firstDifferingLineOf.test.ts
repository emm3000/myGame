import { describe, expect, it } from 'vitest'
import { firstDifferingLineOf } from './firstDifferingLineOf'

const sessions = 'CREATE TABLE sessions (\n    token_digest text,\n    player_id uuid\n);\n'

describe('firstDifferingLineOf', () => {
  it('names the first line of two swapped columns', () => {
    const swapped = 'CREATE TABLE sessions (\n    player_id uuid\n    token_digest text,\n);\n'

    expect(firstDifferingLineOf(sessions, swapped)).toBe(
      "line 2\nDrizzle's:     token_digest text,\nV1's:     player_id uuid",
    )
  })

  it('names the line after the end of a dump that stops early', () => {
    expect(firstDifferingLineOf('a\nb', 'a\nb\nc')).toBe("line 3\nDrizzle's: nothing\nV1's: c")
  })
})
