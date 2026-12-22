import { render } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import { isBusy, openTab, press, ScreenWithTab } from '@/testing/ScreenWithTab.testSupport'
import { useTryAgain } from './useTryAgain'

it('lets the player open another tab while the api has not answered', async () => {
  vi.stubGlobal('fetch', () => new Promise(() => undefined))
  render(
    <ScreenWithTab
      useAction={() => {
        const { isTrying, tryAgain } = useTryAgain(vi.fn())
        return { isBusy: isTrying, start: tryAgain }
      }}
    />,
  )
  await press('Start')

  await press('Learn')

  expect(openTab()).toBe('Learn')
  expect(isBusy()).toBe(true)
})
