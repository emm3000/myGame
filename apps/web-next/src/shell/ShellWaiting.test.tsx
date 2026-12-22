import { render } from '@testing-library/react'
import { beforeEach, expect, it } from 'vitest'
import { goTo } from '@/testing/fakeNavigation.testSupport'
import { ShellWaiting } from './ShellWaiting'
import { tabsInOrder } from './tabs'

const drawAt = (address: string): HTMLElement => {
  goTo(address)
  return render(<ShellWaiting />).container
}

const drawnTabsOf = (frame: HTMLElement): NodeListOf<Element> =>
  frame.querySelectorAll('[data-waiting-tab]')

beforeEach(() => goTo('/'))

it('draws the bar with its three icons before the player is known', () => {
  expect(drawnTabsOf(drawAt('/'))).toHaveLength(tabsInOrder.length)
})

it('writes no word, since the language of the player is not known yet', () => {
  expect(drawAt('/').textContent?.trim()).toBe('')
})

it('says it is busy', () => {
  expect(drawAt('/').querySelector('[aria-busy="true"]')).not.toBeNull()
})

it('draws no bar over a screen that has none', () => {
  expect(drawnTabsOf(drawAt('/reviews'))).toHaveLength(0)
})
