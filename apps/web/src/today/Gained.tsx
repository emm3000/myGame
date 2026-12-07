import type { TownOverview } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { LabelText } from '../design-system/LabelText'
import { amountLineOf } from '../resources/amountLineOf'
import { paidResourcesOf } from '../resources/paidResourcesOf'
import { TodaySection } from './TodaySection'

export function Gained({ away }: { readonly away: TownOverview['away'] }): ReactElement | null {
  const copy = usePlayerCopy()
  if (away === null) {
    return null
  }
  const { gained } = away
  const resources = paidResourcesOf(gained)
  if (resources.length === 0) {
    return null
  }
  return (
    <TodaySection title={copy.chrome((catalog) => catalog.todayGained())}>
      <ul className="m-0 flex list-none flex-col gap-1 rounded-md bg-surface-sunken p-4 font-sans text-body text-ink">
        {resources.map((resource) => (
          <li key={resource}>
            <LabelText label={copy.chrome((catalog) => amountLineOf(catalog, resource, gained))} />
          </li>
        ))}
      </ul>
    </TodaySection>
  )
}
