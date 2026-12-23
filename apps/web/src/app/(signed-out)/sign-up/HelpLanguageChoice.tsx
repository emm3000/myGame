import type { Scaffold } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { useSignedOutCopy } from '@/copy/useSignedOutCopy'
import { LabelText } from '@/design-system/LabelText'
import { lineLabelOf } from '@/design-system/lineLabelOf'
import { ScaffoldChoice } from '@/design-system/ScaffoldChoice'

export interface HelpLanguageChoiceProps {
  readonly picked: Scaffold
  readonly isDisabled: boolean
  readonly onPick: (scaffold: Scaffold) => void
}

export function HelpLanguageChoice(props: HelpLanguageChoiceProps): ReactElement {
  const { catalog, language } = useSignedOutCopy()
  return (
    <div className="flex flex-col gap-2">
      <ScaffoldChoice
        {...props}
        legend={catalog.scaffoldLabel()}
        lines={{ es: catalog.scaffoldEs(), none: catalog.scaffoldNone() }}
      />
      <p className="m-0 font-sans text-caption text-ink-muted">
        <LabelText label={lineLabelOf(catalog.authSignUpScaffoldChange(), language)} />
      </p>
    </div>
  )
}
