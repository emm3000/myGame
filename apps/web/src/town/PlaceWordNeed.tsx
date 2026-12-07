import type { TownOverview } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { LabelText } from '../design-system/LabelText'
import { Track } from '../design-system/Track'
import { heldWordsOf, type WordsNeeded, wordNeedLineOf } from './wordNeedLineOf'

export function PlaceWordNeed({
  wordsNeeded,
  overview,
}: {
  readonly wordsNeeded: WordsNeeded
  readonly overview: TownOverview
}): ReactElement {
  const copy = usePlayerCopy()
  return (
    <div className="flex flex-col gap-2">
      <p className="m-0 font-sans text-body text-ink">
        <LabelText label={wordNeedLineOf(copy, wordsNeeded, overview)} />
      </p>
      <Track
        value={heldWordsOf(wordsNeeded.standing, overview)}
        total={wordsNeeded.count}
        fillClass="fill-ink"
      />
    </div>
  )
}
