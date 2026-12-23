import { fireEvent, render, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { ButtonLink } from './ButtonLink'

it('opens its address through Next.js, with no page load', () => {
  render(
    <ButtonLink href="/learn" tone="go">
      Learn
    </ButtonLink>,
  )

  const isOpenedByTheBrowser = fireEvent.click(screen.getByRole('link', { name: 'Learn' }))

  expect(isOpenedByTheBrowser).toBe(false)
  expect(fakeRouter.push).toHaveBeenCalledWith('/learn')
})
