import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { linePatternOf } from '@/copy/linePatternOf.testSupport'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openLearn, secondLessonNext, shownLesson } from './openLearn.testSupport'

const openLearnOf = async (overrides: Partial<LearnerOverview>): Promise<void> => {
  startFakeApi({ learner: secondLessonNext(overrides) })
  await openLearn()
}

const firstBand = { band: 1, count: 12, total: 875 } as const
const secondBand = { band: 2, count: 0, total: 500 } as const

it('says how many words of each started band the player holds', async () => {
  await openLearnOf({ bandLines: [firstBand, secondBand] })

  expect(screen.getByText(es.lessonsBandLine(firstBand))).toBeDefined()
  expect(screen.getByText(es.lessonsBandLine(secondBand))).toBeDefined()
})

it('says nothing before a band starts', async () => {
  await openLearnOf({ bandLines: [] })

  const anyBandLine = linePatternOf(
    [en, es].map((catalog) => catalog.lessonsBandLine({ band: 101, count: 202, total: 303 })),
    [101, 202, 303],
  )
  expect(shownLesson(2)).toBeDefined()
  expect(screen.queryByText(anyBandLine)).toBeNull()
})

it('stays in Spanish in the English phase', async () => {
  await openLearnOf({ bandLines: [firstBand], chromePhase: 'english' })

  expect(screen.getByText(es.lessonsBandLine(firstBand))).toBeDefined()
})

it('is written in English under none', async () => {
  await openLearnOf({ bandLines: [firstBand], scaffold: 'none', chromePhase: 'english' })

  expect(screen.getByText(en.lessonsBandLine(firstBand))).toBeDefined()
})
