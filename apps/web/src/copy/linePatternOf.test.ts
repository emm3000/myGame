import { es } from '@mygame/catalog'
import { expect, it } from 'vitest'
import { linePatternOf } from './linePatternOf.testSupport'

it('matches the line with any text in each hole', () => {
  const pattern = linePatternOf([es.schoolLessonTitle({ number: 'NUMBER' })], ['NUMBER'])

  expect(pattern.test(es.schoolLessonTitle({ number: 12 }))).toBe(true)
})

it('refuses a hole the line does not hold', () => {
  expect(() => linePatternOf([es.schoolLessonTitle({ number: 'NUMBER' })], ['PLACE'])).toThrow()
})
