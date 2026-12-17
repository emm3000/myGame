import { screen } from '@testing-library/react'

export const goControls = (): ReadonlyArray<string | null> =>
  [...screen.queryAllByRole('button'), ...screen.queryAllByRole('link')]
    .filter((control) => control.getAttribute('data-tone') === 'go')
    .map((control) => control.textContent)
