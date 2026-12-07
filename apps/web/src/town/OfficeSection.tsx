import { type ReactElement, type Ref, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { focusTargetClass } from '../design-system/focusTargetClass'
import { LabelText } from '../design-system/LabelText'
import { HiringSection } from './HiringSection'
import type { LiveTown } from './liveTown'
import type { TownHiring } from './useTownHiring'

export function OfficeSection({
  town,
  hiring,
  titleRef,
}: {
  readonly town: LiveTown
  readonly hiring: TownHiring
  readonly titleRef: Ref<HTMLHeadingElement>
}): ReactElement {
  const titleId = useId()
  const copy = usePlayerCopy()
  return (
    <section aria-labelledby={titleId} className="flex min-w-0 flex-col gap-4">
      <h3
        id={titleId}
        ref={titleRef}
        tabIndex={-1}
        className={`m-0 font-sans text-heading text-ink ${focusTargetClass}`}
      >
        <LabelText label={copy.chrome((catalog) => catalog.namesPlacesOffice())} />
      </h3>
      <HiringSection town={town} hiring={hiring} />
    </section>
  )
}
