import { en, es } from '@mygame/catalog'
import { expect, it } from 'vitest'
import { refusalLineOf } from './refusalLineOf'

it('reads a refusal the api did not answer as a failed exchange', () => {
  expect(refusalLineOf(es, { kind: 'Unexpected' })).toBe(
    'No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.',
  )
})

it('says what is wrong with a refused own sentence', () => {
  expect(refusalLineOf(es, { kind: 'OwnSentenceRefused', params: { fault: 'tooLong' } })).toBe(
    'Escribe 200 caracteres o menos.',
  )
  expect(refusalLineOf(en, { kind: 'OwnSentenceRefused', params: { fault: 'blank' } })).toBe(
    'Write a sentence first.',
  )
})

it('says the sentence checks of the day are used up', () => {
  expect(
    refusalLineOf(es, {
      kind: 'FeedbackBudgetSpent',
      params: { nextAt: '2026-12-17T08:00:00.000Z' },
    }),
  ).toBe('Ya usaste las revisiones de frases de hoy. Inténtalo más tarde.')
})

it('reads a refusal from the catalog it is given', () => {
  expect(refusalLineOf(en, { kind: 'InvalidCredentials' })).toBe(
    'The email or the password is not correct.',
  )
})
