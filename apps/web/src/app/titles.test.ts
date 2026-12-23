import { globSync } from 'node:fs'
import { join } from 'node:path'
import type { Metadata } from 'next'
import { beforeEach, expect, it } from 'vitest'
import { learnerAt, studyLesson } from '@/learner/learnerAt.testSupport'
import { type FakeApi, knownText, startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  lessonWith,
  readableWord,
} from './(signed-in)/learn/lessons/[lessonId]/openLesson.testSupport'

interface AddressParts {
  readonly params: Promise<{ readonly lessonId: string; readonly textId: string }>
}

interface Page {
  readonly metadata?: Metadata
  readonly generateMetadata?: (address: AddressParts) => Promise<Metadata>
}

const pageFiles = globSync('**/page.tsx', { cwd: import.meta.dirname })

const addressOf = (pageFile: string): string =>
  `/${pageFile
    .split('/')
    .filter((folder) => folder !== 'page.tsx' && !folder.startsWith('('))
    .join('/')}`

const readTitle = async (pageFile: string): Promise<Metadata['title']> => {
  const page: Page = await import(join(import.meta.dirname, pageFile))
  const params = Promise.resolve({ lessonId: 'lesson-2', textId: knownText.id })
  const metadata = page.metadata ?? (await page.generateMetadata?.({ params }))
  return metadata?.title
}

const readTitles = async (): Promise<Record<string, Metadata['title']>> =>
  Object.fromEntries(
    await Promise.all(
      pageFiles.map(async (pageFile) => [addressOf(pageFile), await readTitle(pageFile)] as const),
    ),
  )

let api: FakeApi

beforeEach(() => {
  api = startFakeApi({
    learner: learnerAt(studyLesson(1), {
      lessons: [lessonWith(1, readableWord('home')), lessonWith(2, readableWord('town'))],
    }),
  })
})

it('gives no two addresses the same title', async () => {
  const titles = Object.values(await readTitles())

  expect(titles.filter((title, index) => titles.indexOf(title) !== index)).toEqual([])
})

it('names each address in English, also for a player with Spanish help', async () => {
  expect(await readTitles()).toEqual({
    '/': 'Today',
    '/learn': 'Learn',
    '/learn/lessons/[lessonId]': 'Lesson 2',
    '/learn/texts/[textId]': 'A New Course',
    '/me': 'Me',
    '/placement': 'Placement',
    '/reviews': 'Reviews',
    '/sign-in': 'Sign in',
    '/sign-up': 'Create your account',
    '/forgot-password': 'Reset your password',
    '/reset-password': 'Choose a new password',
    '/verify-email': 'Confirm your email',
  })
})

it('never reads the reviews for their title, because reading them writes', async () => {
  await readTitles()

  expect(api.asked.filter((address) => address.endsWith('/reviews'))).toEqual([])
})
