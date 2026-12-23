import { fireEvent, render, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { TextLink } from './TextLink'

it('opens its address through Next.js, with no page load', () => {
  render(<TextLink href="/learn">Learn</TextLink>)

  const isOpenedByTheBrowser = fireEvent.click(screen.getByRole('link', { name: 'Learn' }))

  expect(isOpenedByTheBrowser).toBe(false)
  expect(fakeRouter.push).toHaveBeenCalledWith('/learn')
})
