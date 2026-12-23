import { expect, it } from 'vitest'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { learnerWith, lessonWith, readableWord, reviewedWord } from './openLesson.testSupport'
import { generateMetadata } from './page'

const readTitleOf = async (lessonId: string): Promise<unknown> => {
  const { title } = await generateMetadata({
    params: Promise.resolve({ lessonId }),
    searchParams: Promise.resolve({}),
  })
  return title
}

it('names a lesson by its number', async () => {
  startFakeApi({
    learner: learnerWith([
      lessonWith(1, readableWord('home')),
      lessonWith(2, readableWord('town')),
    ]),
  })

  expect(await readTitleOf('lesson-2')).toBe('Lesson 2')
})

it('takes the title of Learn for a lesson that does not exist', async () => {
  startFakeApi({ learner: knownLearner })

  expect(await readTitleOf('lesson-9')).toBe('Learn')
})

it('takes the title of Learn for a lesson with no word to read', async () => {
  startFakeApi({ learner: learnerWith([lessonWith(1, reviewedWord('home'))]) })

  expect(await readTitleOf('lesson-1')).toBe('Learn')
})

it.each([
  ['answers an error', { learnerStatus: 500 }],
  ['does not answer', { isStopped: true }],
  ['finds no session', { player: 'signedOut' }],
] as const)(
  'takes the title of Learn, with no error of its own, when the api %s',
  async (_, api) => {
    startFakeApi(api)

    expect(await readTitleOf('lesson-1')).toBe('Learn')
  },
)
