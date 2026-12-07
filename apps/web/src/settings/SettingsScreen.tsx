import type { Scaffold } from '@mygame/contracts'
import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { FormAlert } from '../design-system/FormAlert'
import { LabelText } from '../design-system/LabelText'
import { ScaffoldChoice } from '../design-system/ScaffoldChoice'
import { refusalLineOf } from '../refusals/refusalLineOf'
import { ThemeChoice } from './ThemeChoice'
import type { SettingChange } from './useScaffoldSetting'
import type { ThemeSetting } from './useThemePick'

export interface SettingsScreenProps {
  readonly stored: Scaffold
  readonly change: SettingChange
  readonly onPick: (scaffold: Scaffold) => void
  readonly theme: ThemeSetting
}

function ChangeNote({ change }: { readonly change: SettingChange }): ReactElement | null {
  const { fixedCopy } = usePlayerCopy()
  switch (change.kind) {
    case 'untouched':
    case 'refused':
      return null
    case 'saving':
      return <LabelText label={fixedCopy((catalog) => catalog.settingsSaving())} />
    case 'saved':
      return <LabelText label={fixedCopy((catalog) => catalog.settingsSaved())} />
    default: {
      const unreachable: never = change
      return unreachable
    }
  }
}

function ChangeRefusal({ change }: { readonly change: SettingChange }): ReactElement | null {
  const { fixedCopy } = usePlayerCopy()
  if (change.kind !== 'refused') {
    return null
  }
  return <FormAlert message={fixedCopy((catalog) => refusalLineOf(catalog, change.refusal))} />
}

export function SettingsScreen({
  stored,
  change,
  onPick,
  theme,
}: SettingsScreenProps): ReactElement {
  const titleId = useId()
  const { fixedCopy } = usePlayerCopy()
  const isSaving = change.kind === 'saving'
  const legend = fixedCopy((catalog) => catalog.scaffoldLabel())
  const scaffoldLines: Readonly<Record<Scaffold, string>> = {
    es: fixedCopy((catalog) => catalog.scaffoldEs()).text,
    none: fixedCopy((catalog) => catalog.scaffoldNone()).text,
  }
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-6">
      <h1 id={titleId} className="m-0 font-sans text-display text-ink">
        <LabelText label={fixedCopy((catalog) => catalog.settingsTitle())} />
      </h1>
      <ThemeChoice picked={theme.picked} onPick={theme.pick} />
      <div lang={legend.language} className="flex flex-col gap-4">
        <ScaffoldChoice
          legend={legend.text}
          lines={scaffoldLines}
          picked={isSaving ? change.scaffold : stored}
          isDisabled={isSaving}
          onPick={onPick}
        />
        <p className="m-0 font-sans text-caption text-ink-muted">
          <LabelText label={fixedCopy((catalog) => catalog.settingsCardsKept())} />
        </p>
        <p role="status" className="m-0 font-sans text-body text-ink">
          <ChangeNote change={change} />
        </p>
        <ChangeRefusal change={change} />
      </div>
    </section>
  )
}
