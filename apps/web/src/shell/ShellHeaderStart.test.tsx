import { en, es } from '@mygame/catalog'
import { screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import type { CopyLanguage } from '@/copy/playerCopyOf'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'

const header = (): HTMLElement => screen.getByRole('banner')

it('titles Today', async () => {
  startFakeApi()

  await openSignedIn('/')

  expect(within(header()).getByRole('heading', { level: 1, name: 'Hoy' })).toBeDefined()
})

it.each(['/', '/learn', '/me'])('draws no back link on the tab root %s', async (address) => {
  startFakeApi()

  await openSignedIn(address)

  expect(within(header()).queryByRole('link')).toBeNull()
})

it.each([
  ['/learn/texts/text-1', 'Aprender', '/learn'],
  ['/reviews', 'Hoy', '/'],
  ['/placement', 'Hoy', '/'],
  ['/learn/lessons/lesson-1', 'Hoy', '/'],
])('links back from %s to %s, its open tab or Today on a task', async (address, tab, root) => {
  startFakeApi()

  await openSignedIn(address)

  const back = within(header()).getByRole('link')
  expect([back.textContent, back.getAttribute('href')]).toEqual([tab, root])
})

it('gives the back link control height', async () => {
  startFakeApi()

  await openSignedIn('/learn/texts/text-1')

  expect(within(header()).getByRole('link').classList.contains('min-h-control')).toBe(true)
})

it.each(['/learn', '/learn/texts/text-1'])(
  'keeps Townword off the header at %s',
  async (address) => {
    startFakeApi()

    await openSignedIn(address)

    expect(within(header()).queryByText(es.shellTitle())).toBeNull()
  },
)

it.each<[string, CopyLanguage, string]>([
  ['Spanish alone in the Spanish phase', { scaffold: 'es', chromePhase: 'scaffold' }, 'Aprender'],
  [
    'English over Spanish in the both phase',
    { scaffold: 'es', chromePhase: 'both' },
    'Learn Aprender',
  ],
  ['English alone in the English phase', { scaffold: 'es', chromePhase: 'english' }, 'Learn'],
  ['English under none', { scaffold: 'none', chromePhase: 'english' }, en.shellNavigationLearn()],
])('names the way back to Learn in %s', async (_phase, language, name) => {
  startFakeApi({ learner: { ...knownLearner, ...language } })

  await openSignedIn('/learn/texts/text-1')

  expect(within(header()).getByRole('link', { name })).toBeDefined()
})
