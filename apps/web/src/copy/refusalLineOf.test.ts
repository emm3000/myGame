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

it('says at what local time the next call opens', () => {
  const nextAt = new Date(2026, 11, 28, 9, 5).toISOString()

  expect(refusalLineOf(en, { kind: 'CallBudgetSpent', params: { nextAt } })).toBe(
    'No more calls for now. The next one opens 09:05.',
  )
})

it('says a call needs three phrases already studied', () => {
  expect(refusalLineOf(es, { kind: 'NotEnoughCallPhrases' })).toBe(
    'Dana necesita tres frases que ya hayas estudiado. Sigue con tus lecciones.',
  )
})

it('says the line of each refusal of a reply on a call', () => {
  expect([
    refusalLineOf(en, { kind: 'UnknownCall' }),
    refusalLineOf(en, { kind: 'CallOver' }),
    refusalLineOf(en, { kind: 'ReplyRefused', params: { fault: 'blank' } }),
    refusalLineOf(en, { kind: 'CallUnavailable', params: { resendsLeft: 1, saidWordIds: [] } }),
  ]).toEqual([
    "This call isn't here anymore.",
    'This call is over.',
    "Dana can't read that. Write it in English, in 300 characters or fewer.",
    'The line broke up. What you said is still here.',
  ])
})

it('reads a refusal from the catalog it is given', () => {
  expect(refusalLineOf(en, { kind: 'InvalidCredentials' })).toBe(
    'The email or the password is not correct.',
  )
})
