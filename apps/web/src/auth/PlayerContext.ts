import type { Player } from '@mygame/contracts'
import { createContext } from 'react'

export const PlayerContext = createContext<Player | undefined>(undefined)
