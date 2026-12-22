import { expect, it } from 'vitest'
import { knownText, nothingDue, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { readReviews, readText } from './readApi'

it('reads the text of an id', async () => {
  startFakeApi()

  expect(await readText(knownText.id)).toEqual(knownText)
})

it('reads nothing when the api has no such text', async () => {
  startFakeApi()

  expect(await readText('no-such-text')).toBeUndefined()
})

it('sends a player with no session to the sign-in screen', async () => {
  startFakeApi({ player: 'signedOut' })

  await expect(readText(knownText.id)).rejects.toThrow('redirected to /sign-in')
})

it('fails when the api cannot give the text, for error.tsx to draw', async () => {
  startFakeApi({ textStatus: 500 })

  await expect(readText(knownText.id)).rejects.toThrow('the api answered 500 to /texts/text-1')
})

it('fails when the api does not answer', async () => {
  startFakeApi({ isStopped: true })

  await expect(readText(knownText.id)).rejects.toThrow('fetch failed')
})

it('fails when what the api answers is not a text', async () => {
  startFakeApi({ text: { ...knownText, title: '' } })

  await expect(readText(knownText.id)).rejects.toThrow('title')
})

it('keeps an id with a slash inside its own part of the address', async () => {
  const api = startFakeApi()

  await readText('../learner')

  expect(api.asked).toEqual(['http://api.test/texts/..%2Flearner'])
})

it('reads the reviews', async () => {
  startFakeApi()

  expect(await readReviews()).toEqual(nothingDue)
})

it('sends a player with no session from the reviews to the sign-in screen', async () => {
  startFakeApi({ player: 'signedOut' })

  await expect(readReviews()).rejects.toThrow('redirected to /sign-in')
})

it('fails when the api cannot give the reviews', async () => {
  startFakeApi({ reviewsStatus: 500 })

  await expect(readReviews()).rejects.toThrow('the api answered 500 to /reviews')
})

it('fails when the api does not answer for the reviews', async () => {
  startFakeApi({ isStopped: true })

  await expect(readReviews()).rejects.toThrow('fetch failed')
})

it('fails when what the api answers is not the reviews', async () => {
  startFakeApi({ reviews: { ...nothingDue, readAt: 'yesterday' } })

  await expect(readReviews()).rejects.toThrow('readAt')
})
