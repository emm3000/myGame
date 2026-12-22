import type { Placement } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { answerPlacement } from '@/api/sendApi'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ChoiceWalk } from '@/design-system/ChoiceWalk'
import { FormAlert } from '@/design-system/FormAlert'
import type { StepFocus } from '@/design-system/useStepFocus'
import { BandScores } from './BandScores'
import { usePlacementSend } from './usePlacementSend'

export interface PlacementAskingProps {
  readonly asking: Extract<Placement, { readonly kind: 'asking' }>
  readonly word: StepFocus
}

export function PlacementAsking({ asking, word }: PlacementAskingProps): ReactElement {
  const { band, items, scores } = asking
  const { fixedCopy } = usePlayerCopy()
  const { isSending, isRefused, send } = usePlacementSend(answerPlacement)
  const prompt = fixedCopy((catalog) => catalog.placementPrompt())
  return (
    <div className="flex flex-col gap-4">
      {scores.length > 0 && <BandScores scores={scores} />}
      <ChoiceWalk
        items={items}
        lines={{
          heading: fixedCopy((catalog) => catalog.placementBand({ band })),
          prompt,
          next: fixedCopy((catalog) => catalog.placementNext()),
          choose: fixedCopy((catalog) => catalog.placementChoose()),
          send: fixedCopy((catalog) => catalog.placementSendBand({ band })),
          sending: fixedCopy((catalog) => catalog.placementSending()),
          progressOf: (number, total) =>
            fixedCopy((catalog) => catalog.placementProgress({ number, total })),
        }}
        choiceLanguage={prompt.language}
        word={word}
        isSending={isSending}
        onSend={(answers) => send({ band, answers: [...answers] })}
      />
      {isRefused && <FormAlert message={fixedCopy((catalog) => catalog.refusalUnexpected())} />}
    </div>
  )
}
