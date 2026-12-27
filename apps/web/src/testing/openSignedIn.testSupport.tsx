import { render } from '@testing-library/react'
import type { ReactElement } from 'react'
import SignedInLayout from '@/app/(signed-in)/layout'
import { fakeRouter } from './fakeNavigation.testSupport'

const drawOpenScreen = async (): Promise<ReactElement> => <p>The open screen</p>

export const openSignedIn = async (
  address: string,
  drawScreen: () => Promise<ReactElement> = drawOpenScreen,
): Promise<void> => {
  const drawSignedIn = async (): Promise<ReactElement> =>
    SignedInLayout({ children: await drawScreen() })
  fakeRouter.push(address)
  fakeRouter.push.mockClear()
  fakeRouter.prefetch.mockClear()
  const { rerender } = render(await drawSignedIn())
  fakeRouter.refresh.mockReset()
  fakeRouter.refresh.mockImplementation(() => void drawSignedIn().then(rerender))
}
