import { en, es } from '@mygame/catalog'
import { screen, within } from '@testing-library/react'
import { notFound } from 'next/navigation'
import { expect, it } from 'vitest'
import type { CopyLanguage } from '@/copy/playerCopyOf'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openUnderLearn } from './openUnderLearn.testSupport'

const pageOfNothing = async (): Promise<never> => notFound()

it.each<[string, CopyLanguage, typeof en | typeof es]>([
  ['Spanish', { scaffold: 'es', chromePhase: 'scaffold' }, es],
  ['English', { scaffold: 'none', chromePhase: 'english' }, en],
])('says there is nothing to read, inside the shell, in %s', async (_case, language, catalog) => {
  startFakeApi({ learner: { ...knownLearner, ...language } })

  await openUnderLearn('/learn/texts/no-such-text', pageOfNothing)

  const main = within(screen.getByRole('main'))
  expect(main.getByRole('heading', { level: 1 }).textContent).toBe(catalog.shellNavigationLearn())
  expect(main.getByText(catalog.lessonsLessonNothingToRead())).toBeDefined()
  expect(main.getByRole('link', { name: catalog.lessonsGoToLessons() }).getAttribute('href')).toBe(
    '/learn',
  )
  expect(screen.getByRole('navigation')).toBeDefined()
})
