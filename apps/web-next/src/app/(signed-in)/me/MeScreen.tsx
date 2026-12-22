'use client'
import type { Scaffold } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { HelpLanguageChoice } from './HelpLanguageChoice'
import { MeTitled } from './MeTitled'
import { ThemeChoice } from './ThemeChoice'

export function MeScreen({ scaffold }: { readonly scaffold: Scaffold }): ReactElement {
  return (
    <MeTitled>
      <ThemeChoice />
      <HelpLanguageChoice stored={scaffold} />
    </MeTitled>
  )
}
