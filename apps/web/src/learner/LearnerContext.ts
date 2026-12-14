import { createContext } from 'react'
import type { LearnerHandle } from './useLearner'

export const LearnerContext = createContext<LearnerHandle | undefined>(undefined)
