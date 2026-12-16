import { es } from '@mygame/catalog'
import type { TownNewsItem } from '@mygame/contracts'
import { expect, it } from 'vitest'
import { playerCopyOf } from '../copy/playerCopyOf'
import { newsRowOf } from './newsRowOf'

const spanishCopy = playerCopyOf({ scaffold: 'es', chromePhase: 'scaffold' })
const noScaffold = playerCopyOf({ scaffold: 'none', chromePhase: 'english' })

const now = new Date('2026-11-10T09:00:00.000Z')
const occurredAt = '2026-11-10T08:50:00.000Z'
const noAmounts = { money: 0, food: 0, power: 0, material: 0 }
const refund = { money: 0, food: 40, power: 0, material: 1200 }

const lineOf = (item: TownNewsItem): string => newsRowOf(spanishCopy, item, now).line.text

it('writes a finished building work with its place and level', () => {
  expect(
    lineOf({
      kind: 'buildingWorkFinished',
      params: { building: 'powerStation', level: 2 },
      occurredAt,
    }),
  ).toBe('Central eléctrica: ahora en nivel 2.')
})

it('writes a stopped building work with its place and level', () => {
  expect(
    lineOf({
      kind: 'buildingWorkStopped',
      params: { building: 'homes', level: 3, refund },
      occurredAt,
    }),
  ).toBe('Paraste la obra: Hogares, nivel 3.')
})

it('writes a studied lesson', () => {
  expect(lineOf({ kind: 'lessonStudied', params: { lessonId: 'lesson-1' }, occurredAt })).toBe(
    'Estudiaste una lección.',
  )
})

it('writes a stopped lesson', () => {
  expect(lineOf({ kind: 'lessonStopped', params: { lessonId: 'lesson-2' }, occurredAt })).toBe(
    'Paraste el estudio de una lección.',
  )
})

it('writes an earned skill with its resource and percent', () => {
  expect(
    lineOf({
      kind: 'skillEarned',
      params: { lessonId: 'lesson-1', resource: 'food', ratePercent: 5 },
      occurredAt,
    }),
  ).toBe('Ganaste una habilidad de comida: +5 % de comida.')
})

it('writes delivered workers agreeing with the count', () => {
  expect(
    lineOf({ kind: 'hiringDelivered', params: { hire: 'worker', count: 1 }, occurredAt }),
  ).toBe('Contrataste 1 trabajador.')
})

it('writes delivered trucks agreeing with the count', () => {
  expect(lineOf({ kind: 'hiringDelivered', params: { hire: 'truck', count: 3 }, occurredAt })).toBe(
    'Contrataste 3 camiones.',
  )
})

it('writes a stopped hiring with the hires delivered of the hires ordered', () => {
  expect(
    lineOf({
      kind: 'hiringStopped',
      params: { hire: 'worker', delivered: 2, stopped: 3, refund },
      occurredAt,
    }),
  ).toBe('Paraste la contratación de trabajadores: llegaron 2 de 5.')
})

it('writes a stopped hiring with one hire delivered in the singular', () => {
  expect(
    lineOf({
      kind: 'hiringStopped',
      params: { hire: 'truck', delivered: 1, stopped: 4, refund },
      occurredAt,
    }),
  ).toBe('Paraste la contratación de camiones: llegó 1 de 5.')
})

it('writes the town becoming a city', () => {
  expect(lineOf({ kind: 'becameCity', occurredAt })).toBe('Tu pueblo ahora es una ciudad.')
})

it('names the refund of a stopped work', () => {
  expect(
    newsRowOf(
      spanishCopy,
      {
        kind: 'buildingWorkStopped',
        params: { building: 'homes', level: 3, refund },
        occurredAt,
      },
      now,
    ).amounts?.text,
  ).toBe(es.reportNewsRefund({ amounts: '40 de comida y 1\u202f200 de material' }))
})

it('names the refund of a stopped hiring', () => {
  expect(
    newsRowOf(
      spanishCopy,
      {
        kind: 'hiringStopped',
        params: { hire: 'worker', delivered: 2, stopped: 3, refund },
        occurredAt,
      },
      now,
    ).amounts?.text,
  ).toBe(es.reportNewsRefund({ amounts: '40 de comida y 1\u202f200 de material' }))
})

it('draws no refund line for a stop that cost nothing', () => {
  expect(
    newsRowOf(
      spanishCopy,
      {
        kind: 'buildingWorkStopped',
        params: { building: 'homes', level: 3, refund: noAmounts },
        occurredAt,
      },
      now,
    ).amounts?.text,
  ).toBeUndefined()
})

it('names no refund for a stopped lesson', () => {
  expect(
    newsRowOf(
      spanishCopy,
      { kind: 'lessonStopped', params: { lessonId: 'lesson-2' }, occurredAt },
      now,
    ).amounts?.text,
  ).toBeUndefined()
})

it('reads the instant of the news', () => {
  expect(newsRowOf(spanishCopy, { kind: 'becameCity', occurredAt }, now).instant.text).toBe(
    'Hoy, 09:50',
  )
})

it('writes a news row from the copy it is given', () => {
  const row = newsRowOf(
    noScaffold,
    {
      kind: 'buildingWorkStopped',
      params: { building: 'homes', level: 3, refund: { ...noAmounts, money: 60 } },
      occurredAt,
    },
    now,
  )

  expect([row.line.text, row.amounts?.text]).toEqual([
    'You stopped the work: Homes, level 3.',
    'Back to you: 60 money',
  ])
})

it('names an instant from today from the copy it is given', () => {
  const row = newsRowOf(
    noScaffold,
    { kind: 'lessonStudied', params: { lessonId: 'lesson-1' }, occurredAt },
    now,
  )

  expect(row.instant.text).toBe('Today, 09:50')
})
