import type { Scaffold } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { RadioChoice } from './RadioChoice'

export interface ScaffoldChoiceProps {
  readonly legend: string
  readonly lines: Readonly<Record<Scaffold, string>>
  readonly picked: Scaffold
  readonly isDisabled: boolean
  readonly onPick: (scaffold: Scaffold) => void
}

const scaffolds: ReadonlyArray<Scaffold> = ['es', 'none']

export function ScaffoldChoice({ lines, ...choice }: ScaffoldChoiceProps): ReactElement {
  return (
    <RadioChoice
      {...choice}
      name="scaffold"
      options={scaffolds.map((scaffold) => ({ value: scaffold, line: lines[scaffold] }))}
    />
  )
}
