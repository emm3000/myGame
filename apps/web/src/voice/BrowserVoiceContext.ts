import { createContext } from 'react'
import type { BrowserVoice } from './BrowserVoice'

export const BrowserVoiceContext = createContext<BrowserVoice | undefined>(undefined)
