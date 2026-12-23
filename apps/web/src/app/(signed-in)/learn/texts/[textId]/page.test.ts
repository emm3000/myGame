import { expect, it } from 'vitest'
import { knownText, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { generateMetadata } from './page'

const readTitleOf = async (textId: string): Promise<unknown> => {
  const { title } = await generateMetadata({
    params: Promise.resolve({ textId }),
    searchParams: Promise.resolve({}),
  })
  return title
}

it('names a text by its own title', async () => {
  startFakeApi()

  expect(await readTitleOf(knownText.id)).toBe('A New Course')
})

it('takes the title of Learn for a text that cannot be read yet', async () => {
  startFakeApi()

  expect(await readTitleOf('text-9')).toBe('Learn')
})

it.each([
  ['answers an error', { textStatus: 500 }],
  ['does not answer', { isStopped: true }],
  ['finds no session', { player: 'signedOut' }],
] as const)(
  'takes the title of Learn, with no error of its own, when the api %s',
  async (_, api) => {
    startFakeApi(api)

    expect(await readTitleOf(knownText.id)).toBe('Learn')
  },
)
