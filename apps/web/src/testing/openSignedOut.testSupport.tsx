import { act, render } from '@testing-library/react'
import type { ReactElement } from 'react'
import SignedOutLayout from '@/app/(signed-out)/layout'
import { fakeRouter } from './fakeNavigation.testSupport'

export const openSignedOut = async (Page: () => ReactElement): Promise<void> => {
  const screen = await SignedOutLayout({ children: <Page /> })
  fakeRouter.refresh.mockReset()
  await act(async () => void render(screen))
}
