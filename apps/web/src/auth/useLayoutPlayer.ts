import type { Player } from '@mygame/contracts'
import { useContext } from 'react'
import { PlayerContext } from './PlayerContext'

export function useLayoutPlayer(): Player {
  const player = useContext(PlayerContext)
  if (player === undefined) {
    throw new Error('useLayoutPlayer needs the signed-in layout above it')
  }
  return player
}
