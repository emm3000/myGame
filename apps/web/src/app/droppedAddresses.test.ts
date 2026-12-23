import { globSync } from 'node:fs'
import { normalizeAppPath } from 'next/dist/shared/lib/router/utils/app-paths'
import { getRouteMatcher } from 'next/dist/shared/lib/router/utils/route-matcher'
import { getRouteRegex } from 'next/dist/shared/lib/router/utils/route-regex'
import { expect, it } from 'vitest'

const answeringFiles = globSync('**/{page,route}.{tsx,ts,jsx,js}', { cwd: import.meta.dirname })

const answers = (answeringFile: string, address: string): boolean => {
  const appPath = `/${answeringFile.replace(/\.\w+$/, '')}`
  return getRouteMatcher(getRouteRegex(normalizeAppPath(appPath)))(address) !== false
}

const filesAnswering = (address: string): ReadonlyArray<string> =>
  answeringFiles.filter((answeringFile) => answers(answeringFile, address))

it.each([
  '/school',
  '/school/lesson-1',
  '/school/texts/text-1',
  '/school/check/1/8',
  '/settings',
  '/news',
  '/map',
  '/map/3',
  '/report',
  '/town',
  '/town/news',
  '/town/school',
])('has no page at %s, an address of the dropped game', (droppedAddress) => {
  expect(filesAnswering(droppedAddress)).toEqual([])
})

it('finds the page of an address behind a group and a dynamic folder', () => {
  expect(filesAnswering('/learn/lessons/lesson-1')).toEqual([
    '(signed-in)/learn/lessons/[lessonId]/page.tsx',
  ])
})
