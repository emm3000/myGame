import { act, fireEvent, screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  learnerWith,
  lessonWith,
  openLesson,
  readableWord,
  showNextWord,
  wordBlock,
  wordHeading,
} from './openLesson.testSupport'

const onTapWord = (word: string): ReturnType<typeof readableWord> =>
  readableWord(word, { support: { shown: 'onTap', text: `gloss of ${word}`, language: 'es' } })

const openWords = async (...words: ReturnType<typeof readableWord>[]): Promise<void> => {
  startFakeApi({ learner: learnerWith([lessonWith(1, ...words)]) })
  await openLesson(1)
}

const wordButton = (word: string): HTMLElement =>
  within(wordHeading(word)).getByRole('button', { name: word })

const tapWord = (word: string): Promise<void> =>
  act(async () => void fireEvent.click(wordButton(word)))

it('shows a support beside the word at once, in its language', async () => {
  await openWords(readableWord('say'))

  expect(within(wordBlock('say')).getByText('gloss of say').lang).toBe('es')
  expect(within(wordHeading('say')).queryByRole('button')).toBeNull()
})

it('marks a definition as English', async () => {
  const text = 'the place where you live'
  await openWords(readableWord('house', { support: { shown: 'beside', text, language: 'en' } }))

  expect(within(wordBlock('house')).getByText(text).lang).toBe('en')
})

it('shows no support under a word that carries none', async () => {
  await openWords(readableWord('house', { support: null }))

  const lines = within(wordBlock('house')).getAllByRole('paragraph')
  expect(lines.map((line) => line.textContent)).toEqual([
    expect.stringContaining('1'),
    'A frame of house.',
  ])
})

it('hides a support on tap until the player taps the word, and again at a second tap', async () => {
  await openWords(onTapWord('say'))
  expect(screen.queryByText('gloss of say')).toBeNull()

  await tapWord('say')
  expect(within(wordBlock('say')).getByText('gloss of say').lang).toBe('es')
  expect(wordButton('say').getAttribute('aria-expanded')).toBe('true')

  await tapWord('say')
  expect(screen.queryByText('gloss of say')).toBeNull()
})

it('hides the support of the next word after a tap on this one', async () => {
  await openWords(onTapWord('say'), onTapWord('know'))
  await tapWord('say')

  await showNextWord()

  expect(screen.queryByText('gloss of know')).toBeNull()
  expect(wordButton('know').getAttribute('aria-expanded')).toBe('false')
})

it('wraps a long word rather than clipping it', async () => {
  const longWord = 'antidisestablishmentarianism'.repeat(3)

  await openWords(readableWord(longWord))

  expect(wordHeading(longWord).className).toContain('wrap-anywhere')
})
