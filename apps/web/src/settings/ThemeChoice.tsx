import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { RadioChoice, type RadioOption } from '../design-system/RadioChoice'
import type { ThemePick } from './ThemePick'

export interface ThemeChoiceProps {
  readonly picked: ThemePick
  readonly onPick: (pick: ThemePick) => void
}

export function ThemeChoice({ picked, onPick }: ThemeChoiceProps): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const legend = fixedCopy((catalog) => catalog.settingsThemeTitle())
  const options: ReadonlyArray<RadioOption<ThemePick>> = [
    { value: 'system', line: fixedCopy((catalog) => catalog.settingsThemeSystem()).text },
    { value: 'light', line: fixedCopy((catalog) => catalog.settingsThemeLight()).text },
    { value: 'dark', line: fixedCopy((catalog) => catalog.settingsThemeDark()).text },
  ]
  return (
    <div lang={legend.language}>
      <RadioChoice
        name="theme"
        legend={legend.text}
        options={options}
        picked={picked}
        isDisabled={false}
        onPick={onPick}
      />
    </div>
  )
}
