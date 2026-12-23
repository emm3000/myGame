import { act } from '@testing-library/react'

export const comeBackToTheTab = (): Promise<void> =>
  act(async () => void window.dispatchEvent(new Event('focus')))
