import { es } from '@mygame/catalog'
import { screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import TodayLoading from './loading'

it('says Today is loading, inside the shell', async () => {
  startFakeApi()

  await openSignedIn('/', async () => <TodayLoading />)

  expect(screen.getByRole('main').contains(screen.getByText(es.lessonsLoading()))).toBe(true)
})
