import type { Scaffold } from '@mygame/contracts'
import { type ReactElement, useState } from 'react'
import { changeScaffold, type SendOutcome } from '@/api/sendApi'
import { useSend } from '@/api/useSend'
import { refusalLineOf } from '@/copy/refusalLineOf'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { FormAlert } from '@/design-system/FormAlert'
import { LabelText } from '@/design-system/LabelText'
import { ScaffoldChoice } from '@/design-system/ScaffoldChoice'

export function HelpLanguageChoice({ stored }: { readonly stored: Scaffold }): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const [lastSent, setLastSent] = useState(stored)

  const sendPick = (scaffold: Scaffold): Promise<SendOutcome> => {
    setLastSent(scaffold)
    return changeScaffold(scaffold)
  }

  const { isSending, outcome, send } = useSend(sendPick)
  const isSaved = outcome?.kind === 'accepted' && !isSending
  const legend = fixedCopy((catalog) => catalog.scaffoldLabel())
  return (
    <div lang={legend.language} className="flex flex-col gap-4">
      <ScaffoldChoice
        legend={legend.text}
        lines={{
          es: fixedCopy((catalog) => catalog.scaffoldEs()).text,
          none: fixedCopy((catalog) => catalog.scaffoldNone()).text,
        }}
        picked={isSending ? lastSent : stored}
        isDisabled={isSending}
        onPick={send}
      />
      <p className="m-0 font-sans text-caption text-ink-muted">
        <LabelText label={fixedCopy((catalog) => catalog.settingsCardsKept())} />
      </p>
      <p role="status" className="m-0 font-sans text-body text-ink">
        {isSending && <LabelText label={fixedCopy((catalog) => catalog.settingsSaving())} />}
        {isSaved && <LabelText label={fixedCopy((catalog) => catalog.settingsSaved())} />}
      </p>
      {outcome?.kind === 'refused' && (
        <FormAlert message={fixedCopy((catalog) => refusalLineOf(catalog, outcome.refusal))} />
      )}
    </div>
  )
}
