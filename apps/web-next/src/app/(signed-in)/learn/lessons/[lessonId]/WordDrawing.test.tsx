import { readFile } from 'node:fs/promises'
import { join } from 'node:path'
import { expect, it } from 'vitest'
import { palette } from '@/design-system/tokens'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  learnerWith,
  lessonWith,
  openLesson,
  readableWord,
  showNextWord,
  wordBlock,
  wordHeading,
  wordPosition,
} from './openLesson.testSupport'

const sourceFolder = join(import.meta.dirname, '../../../../../../android-export/places')
const windowColor = palette['on-block'].light

const openLessonOf = (...words: ReadonlyArray<string>): Promise<void> => {
  const lesson = lessonWith(1, ...words.map((word) => readableWord(word)))
  startFakeApi({ learner: learnerWith([lesson]) })
  return openLesson(1)
}

const drawingOn = (word: string): SVGSVGElement | null => wordBlock(word).querySelector('svg')

const shapeOf = (shape: Element): Record<string, string> => ({
  shape: shape.tagName,
  ...Object.fromEntries([...shape.attributes].map(({ name, value }) => [name, value])),
})

const sourceDrawing = async (file: string): Promise<Element> => {
  const source = await readFile(join(sourceFolder, file), 'utf8')
  return new DOMParser().parseFromString(source, 'image/svg+xml').documentElement
}

const isWindow = (shape: Element): boolean => shape.getAttribute('fill') === windowColor

it.each([
  ['home', 'homes.svg'],
  ['farm', 'farm.svg'],
  ['factory', 'factory.svg'],
  ['storage', 'storage.svg'],
  ['school', 'school.svg'],
  ['office', 'office.svg'],
])('draws %s as %s does, without its windows', async (word, file) => {
  const source = await sourceDrawing(file)
  const outline = [...source.children].filter((shape) => !isWindow(shape))
  for (const shape of outline) {
    shape.removeAttribute('fill')
  }

  await openLessonOf(word)

  const drawing = drawingOn(word)
  expect(drawing?.getAttribute('viewBox')).toBe(source.getAttribute('viewBox'))
  expect([...(drawing?.children ?? [])].map(shapeOf)).toEqual(outline.map(shapeOf))
})

it('draws the place between the position and the word', async () => {
  await openLessonOf('school')

  const drawing = drawingOn('school')
  expect(drawing?.previousElementSibling?.contains(wordPosition(1, 1))).toBe(true)
  expect(drawing?.nextElementSibling).toBe(wordHeading('school'))
})

it('draws in the color of the text on the block', async () => {
  await openLessonOf('school')

  expect(drawingOn('school')?.getAttribute('fill')).toBe('currentColor')
})

it('hides the drawing from a screen reader, since the word is written beside it', async () => {
  await openLessonOf('school')

  expect(drawingOn('school')?.getAttribute('aria-hidden')).toBe('true')
})

it('draws nothing for any other word', async () => {
  await openLessonOf('school', 'money')

  await showNextWord()

  expect(drawingOn('money')).toBeNull()
})

it('draws nothing for station, since its drawing was a power plant', async () => {
  await openLessonOf('station')

  expect(drawingOn('station')).toBeNull()
})
