import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { ButtonLink } from '../design-system/ButtonLink'
import { LabelText } from '../design-system/LabelText'
import type { Step } from '../town/nextStepCardOf'

export function HoldoutCheckLink({ step }: { readonly step: Step<'holdoutCheck'> }): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  return (
    <ButtonLink
      to="/learn/check/$band/$week"
      params={{ band: String(step.band), week: String(step.week) }}
      tone="go"
    >
      <LabelText label={fixedCopy((catalog) => catalog.schoolHoldoutCheckOpen())} />
    </ButtonLink>
  )
}
