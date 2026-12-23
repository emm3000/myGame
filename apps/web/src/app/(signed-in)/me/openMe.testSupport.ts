import { act, fireEvent, screen } from '@testing-library/react'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import MePage from './page'

export const openMe = (): Promise<void> => openSignedIn('/me', MePage)

export const radio = (name: string): HTMLElement => screen.getByRole('radio', { name })

export const pick = (name: string): Promise<void> =>
  act(async () => void fireEvent.click(radio(name)))

export const pickedRadios = (): ReadonlyArray<string | null | undefined> =>
  screen
    .getAllByRole('radio', { checked: true })
    .map((picked) => picked.closest('label')?.textContent)
