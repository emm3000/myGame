import { type ReactElement, type ReactNode, useId } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { LabelText } from '@/design-system/LabelText'

export function MeTitled({ children }: { readonly children: ReactNode }): ReactElement {
  const titleId = useId()
  const { fixedCopy } = usePlayerCopy()
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-6">
      <h1 id={titleId} className="m-0 font-sans text-display text-ink">
        <LabelText label={fixedCopy((catalog) => catalog.settingsTitle())} />
      </h1>
      {children}
    </section>
  )
}
