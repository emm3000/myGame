import { createContext } from 'react'
import type { BrowserRecorder } from './BrowserRecorder'

export const BrowserRecorderContext = createContext<BrowserRecorder | undefined>(undefined)
