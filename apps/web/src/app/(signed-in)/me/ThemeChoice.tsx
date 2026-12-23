import { type ReactElement, useLayoutEffect, useState } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { pickTheme, shownPick, type ThemePick } from '@/design-system/pickedTheme'
import { RadioChoice } from '@/design-system/RadioChoice'

export function ThemeChoice(): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const [picked, setPicked] = useState<ThemePick>()

  useLayoutEffect(() => setPicked(shownPick()), [])

  const pick = (theme: ThemePick): void => {
    pickTheme(theme)
    setPicked(theme)
  }

  const legend = fixedCopy((catalog) => catalog.settingsThemeTitle())
  return (
    <div lang={legend.language}>
      <RadioChoice
        name="theme"
        legend={legend.text}
        options={[
          { value: 'system', line: fixedCopy((catalog) => catalog.settingsThemeSystem()).text },
          { value: 'light', line: fixedCopy((catalog) => catalog.settingsThemeLight()).text },
          { value: 'dark', line: fixedCopy((catalog) => catalog.settingsThemeDark()).text },
        ]}
        picked={picked}
        isDisabled={false}
        onPick={pick}
      />
    </div>
  )
}
