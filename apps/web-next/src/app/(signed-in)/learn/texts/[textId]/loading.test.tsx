import { es } from '@mygame/catalog'
import { screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import TextLoading from './loading'

it('says the text is loading under the title of Learn', async () => {
  startFakeApi()

  await openSignedIn('/learn/texts/text-1', async () => <TextLoading />)

  const main = within(screen.getByRole('main'))
  expect(main.getByRole('heading', { level: 1 }).textContent).toBe(es.shellNavigationLearn())
  expect(main.getByRole('status').textContent).toBe(es.lessonsLoading())
})
