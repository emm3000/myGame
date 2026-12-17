import { en, es } from '@mygame/catalog'
import { expect, it } from 'vitest'
import { refusalLineOf } from './refusalLineOf'

it('reads a refusal the api did not answer as a failed exchange', () => {
  expect(refusalLineOf(es, 'Unexpected', undefined)).toBe(
    'No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.',
  )
})

it('reads a kind that owes params but carries none as a failed exchange', () => {
  expect(refusalLineOf(es, 'OwnSentenceRefused')).toBe(
    'No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.',
  )
})

it('renders a refused own sentence from its fault', () => {
  expect(
    refusalLineOf(es, 'OwnSentenceRefused', {
      kind: 'OwnSentenceRefused',
      params: { fault: 'tooLong' },
    }),
  ).toBe('Escribe 200 caracteres o menos.')
})

it('renders a spent feedback budget as its line', () => {
  expect(
    refusalLineOf(es, 'FeedbackBudgetSpent', {
      kind: 'FeedbackBudgetSpent',
      params: { nextAt: '2026-12-17T08:00:00.000Z' },
    }),
  ).toBe('Ya usaste las revisiones de frases de hoy. Inténtalo más tarde.')
})

it('reads a refusal from the catalog it is given', () => {
  expect(refusalLineOf(en, 'InvalidCredentials')).toBe('The email or the password is not correct.')
})

it('renders a refusal with params from the catalog it is given', () => {
  expect(
    refusalLineOf(en, 'OwnSentenceRefused', {
      kind: 'OwnSentenceRefused',
      params: { fault: 'blank' },
    }),
  ).toBe('Write a sentence first.')
})
