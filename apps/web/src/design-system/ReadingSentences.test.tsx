import type { WordSupport } from '@mygame/contracts'
import { render, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { ReadingSentences } from './ReadingSentences'

const showReadWord = (shown: WordSupport['shown']): HTMLElement => {
  render(
    <ReadingSentences
      sentences={[
        [
          { text: 'I live by the ', support: null, isReadWord: false },
          { text: 'river', support: { shown, text: 'río', language: 'es' }, isReadWord: true },
        ],
      ]}
      footOf={() => ({ content: null, sentenceRef: undefined })}
    />,
  )
  return screen.getByRole('strong')
}

const lineClassesOf = ({ classList }: HTMLElement): ReadonlyArray<string> =>
  [...classList].filter((name) => /^(underline|no-underline|decoration-.+)$/.test(name))

it('draws a dotted line under a read word with its support beside it', () => {
  const readWord = showReadWord('beside')

  expect(lineClassesOf(readWord)).toEqual(['underline', 'decoration-dotted'])
})

it("draws only the link's solid line under a read word with its support on tap", () => {
  const readWord = showReadWord('onTap')
  const link = screen.getByRole('button', { name: 'river' })

  expect(link.contains(readWord)).toBe(true)
  expect([lineClassesOf(link), lineClassesOf(readWord)]).toEqual([['underline'], []])
})
