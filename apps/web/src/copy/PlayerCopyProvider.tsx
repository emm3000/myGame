'use client'
import type { ReactElement, ReactNode } from 'react'
import { PlayerCopyContext } from './PlayerCopyContext'
import { type CopyLanguage, playerCopyOf } from './playerCopyOf'

export interface PlayerCopyProviderProps extends CopyLanguage {
  readonly children: ReactNode
}

export function PlayerCopyProvider({
  scaffold,
  chromePhase,
  children,
}: PlayerCopyProviderProps): ReactElement {
  return (
    <PlayerCopyContext value={playerCopyOf({ scaffold, chromePhase })}>
      {children}
    </PlayerCopyContext>
  )
}
