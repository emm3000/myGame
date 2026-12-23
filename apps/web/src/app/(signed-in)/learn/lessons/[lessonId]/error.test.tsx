import { en, es } from '@mygame/catalog'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import type { CopyLanguage } from '@/copy/playerCopyOf'
import { comeBackToTheTab } from '@/testing/comeBackToTheTab.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import LessonFailed from './error'

const openFailed = (retry: () => void = vi.fn()): Promise<void> =>
  openSignedIn('/learn/lessons/lesson-1', async () => <LessonFailed retry={retry} />)

it.each<[string, CopyLanguage, typeof en | typeof es]>([
  ['Spanish', { scaffold: 'es', chromePhase: 'scaffold' }, es],
  ['English', { scaffold: 'none', chromePhase: 'english' }, en],
])(
  'says the lessons could not be read, under one title, Learn, in %s',
  async (_case, language, copy) => {
    startFakeApi({ learner: { ...knownLearner, ...language } })

    await openFailed()

    const titles = screen.getAllByRole('heading', { level: 1 }).map((title) => title.textContent)
    expect(titles).toEqual([copy.shellNavigationLearn()])
    expect(within(screen.getByRole('main')).getByRole('alert').textContent).toBe(copy.todayFailed())
  },
)

it('reads the lesson again at a try', async () => {
  startFakeApi()
  const retry = vi.fn()
  await openFailed(retry)

  await act(
    async () => void fireEvent.click(screen.getByRole('button', { name: es.lessonsTryAgain() })),
  )

  expect(retry).toHaveBeenCalledOnce()
})

it('reads the lesson again when the player comes back to the tab', async () => {
  startFakeApi()
  const retry = vi.fn()
  await openFailed(retry)

  await comeBackToTheTab()

  expect(retry).toHaveBeenCalledOnce()
})
