import { en, es } from '@mygame/catalog'
import { act, screen } from '@testing-library/react'
import { expect, it, onTestFinished, vi } from 'vitest'
import type { CopyLanguage } from '@/copy/playerCopyOf'
import { skeletonBlocks } from '@/design-system/loadingSkeleton.testSupport'
import { numberBefore } from '@/design-system/numberBefore'
import { durations } from '@/design-system/tokens'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import LessonLoading from './loading'

const openLoading = (language: Partial<CopyLanguage> = {}): Promise<void> => {
  startFakeApi({ learner: { ...knownLearner, ...language } })
  return openSignedIn('/learn/lessons/lesson-1', async () => <LessonLoading />)
}

it.each<[string, CopyLanguage, typeof en | typeof es]>([
  ['Spanish', { scaffold: 'es', chromePhase: 'scaffold' }, es],
  ['English', { scaffold: 'none', chromePhase: 'english' }, en],
])('says it is loading under the title of Learn, in %s', async (_case, language, catalog) => {
  await openLoading(language)

  expect(screen.getByText(catalog.lessonsLoading()).closest('[role="status"]')).not.toBeNull()
  const titles = screen.getAllByRole('heading', { level: 1 }).map((title) => title.textContent)
  expect(titles).toEqual([catalog.shellNavigationLearn()])
})

it('draws its blocks in the column of the words', async () => {
  vi.useFakeTimers()
  onTestFinished(() => void vi.useRealTimers())
  await openLoading()

  act(() => vi.advanceTimersByTime(numberBefore('ms', durations.reveal)))

  expect(skeletonBlocks()).toHaveLength(3)
  expect(skeletonBlocks().every((block) => block.closest('.max-w-form') !== null)).toBe(true)
})
