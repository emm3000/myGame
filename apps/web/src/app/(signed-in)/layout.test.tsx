import { en, es } from '@mygame/catalog'
import { screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'

it('sends a player with no session to the sign-in screen', async () => {
  startFakeApi({ player: 'signedOut' })

  await expect(openSignedIn('/')).rejects.toThrow('redirected to /sign-in')
})

it('fails when the api does not answer, for error.tsx to draw', async () => {
  startFakeApi({ isStopped: true })

  await expect(openSignedIn('/')).rejects.toThrow('fetch failed')
})

it('fails when the api answers a server error, for error.tsx to draw', async () => {
  startFakeApi({ learnerStatus: 500 })

  await expect(openSignedIn('/')).rejects.toThrow('the api answered 500 to /learner')
})

it('reads the player and the learner on the server, once each', async () => {
  const api = startFakeApi()

  await openSignedIn('/')

  expect(api.asked).toEqual(['http://api.test/auth/session', 'http://api.test/learner'])
})

it("passes the player's cookie on to the api", async () => {
  const api = startFakeApi()

  await openSignedIn('/')

  expect(api.cookies).toEqual(['session=open-session', 'session=open-session'])
})

it('draws the open screen inside the shell', async () => {
  startFakeApi()

  await openSignedIn('/')

  expect(screen.getByRole('main').textContent).toBe('The open screen')
})

it('draws the shell in the language of the learner', async () => {
  startFakeApi({ learner: { ...knownLearner, scaffold: 'none', chromePhase: 'english' } })

  await openSignedIn('/')

  expect(screen.getByRole('link', { name: en.shellNavigationLearn() })).toBeDefined()
  expect(screen.queryByRole('link', { name: es.shellNavigationLearn() })).toBeNull()
})
