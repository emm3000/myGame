import type { ReactElement } from 'react'
import { notFoundFailure } from '@/testing/fakeNavigation.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import NothingToRead from './not-found'

export const openUnderLearn = (
  address: string,
  drawPage: () => Promise<ReactElement>,
): Promise<void> => {
  const drawPageOrNotFound = async (): Promise<ReactElement> => {
    try {
      return await drawPage()
    } catch (failure) {
      if (failure === notFoundFailure) {
        return <NothingToRead />
      }
      throw failure
    }
  }
  return openSignedIn(address, drawPageOrNotFound)
}
