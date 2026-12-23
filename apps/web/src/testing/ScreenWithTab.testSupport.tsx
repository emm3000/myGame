import { act, fireEvent, screen } from '@testing-library/react'
import { type ReactElement, startTransition, useState } from 'react'

export interface ScreenWithTabProps {
  readonly useAction: () => { readonly isBusy: boolean; readonly start: () => void }
}

export function ScreenWithTab({ useAction }: ScreenWithTabProps): ReactElement {
  const [openTab, setOpenTab] = useState('Today')
  const { isBusy, start } = useAction()
  return (
    <main>
      <h1>{openTab}</h1>
      <button type="button" aria-busy={isBusy} onClick={start}>
        Start
      </button>
      <button type="button" onClick={() => startTransition(() => setOpenTab('Learn'))}>
        Learn
      </button>
    </main>
  )
}

export const press = (name: string): Promise<void> =>
  act(async () => void fireEvent.click(screen.getByRole('button', { name })))

export const openTab = (): string | null => screen.getByRole('heading').textContent

export const isBusy = (): boolean =>
  screen.getByRole('button', { name: 'Start' }).getAttribute('aria-busy') === 'true'
