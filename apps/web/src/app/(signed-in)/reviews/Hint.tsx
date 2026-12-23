import type { ReviewHint } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { LabelText } from '@/design-system/LabelText'

export function Hint({ hint }: { readonly hint: ReviewHint }): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  return (
    <div className="flex flex-col gap-1">
      {[...hint.words.entries()].map(([place, word]) => (
        <p key={place} className="m-0 font-sans text-body text-ink">
          <LabelText label={fixedCopy((catalog) => catalog.reviewHint(word))} />
        </p>
      ))}
    </div>
  )
}
