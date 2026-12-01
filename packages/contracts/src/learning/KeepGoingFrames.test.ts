import { describe, expect, it } from 'vitest'
import { KeepGoingFramesSchema } from '../index'

const besideTown = { shown: 'beside', text: 'pueblo', language: 'es' }

const besideHome = { shown: 'beside', text: 'hogar', language: 'es' }

describe('KeepGoingFramesSchema', () => {
  it('reads each offered word with its frames as spans', () => {
    const frames = {
      words: [
        {
          wordId: 'lesson-1-1',
          frames: [
            [
              { text: 'We have a new ', support: null, isReadWord: false },
              { text: 'home', support: besideHome, isReadWord: true },
              { text: ' in this ', support: null, isReadWord: false },
              { text: 'town', support: besideTown, isReadWord: false },
              { text: '.', support: null, isReadWord: false },
            ],
          ],
        },
      ],
    }

    expect(KeepGoingFramesSchema.parse(frames)).toEqual(frames)
  })

  it('reads a read that offers no word', () => {
    expect(KeepGoingFramesSchema.parse({ words: [] })).toEqual({ words: [] })
  })

  it('rejects a span that does not say whether it is the read word', () => {
    const frames = {
      words: [{ wordId: 'lesson-1-1', frames: [[{ text: 'We have a new home.', support: null }]] }],
    }

    expect(KeepGoingFramesSchema.safeParse(frames).success).toBe(false)
  })

  it('rejects an offered word without a frame', () => {
    const frames = { words: [{ wordId: 'lesson-1-1', frames: [] }] }

    expect(KeepGoingFramesSchema.safeParse(frames).success).toBe(false)
  })
})
