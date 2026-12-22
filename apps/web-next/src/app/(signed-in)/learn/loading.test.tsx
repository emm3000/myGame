import { en, es } from '@mygame/catalog'
import { screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import LearnLoading from './loading'

it('says the lessons are loading under the title of Learn', async () => {
  startFakeApi({ learner: { ...knownLearner, chromePhase: 'both' } })

  await openSignedIn('/learn', async () => <LearnLoading />)

  const loadingLine = screen.getByText(en.lessonsLoading()).closest('[role="status"]')
  expect(loadingLine?.textContent).toBe(`${en.lessonsLoading()} ${es.lessonsLoading()}`)
  expect(screen.getByRole('heading', { level: 1 }).textContent).toBe(
    `${en.shellNavigationLearn()} ${es.shellNavigationLearn()}`,
  )
})
