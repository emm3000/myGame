import { render, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { RadioChoice } from './RadioChoice'

it('marks no radio while nothing is picked', () => {
  render(
    <RadioChoice
      name="size"
      legend="Size"
      options={[
        { value: 'small', line: 'Small' },
        { value: 'large', line: 'Large' },
      ]}
      picked={undefined}
      isDisabled={false}
      onPick={() => undefined}
    />,
  )

  expect(screen.getAllByRole('radio')).toHaveLength(2)
  expect(screen.queryByRole('radio', { checked: true })).toBeNull()
})
