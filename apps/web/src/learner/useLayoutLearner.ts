import { useContext } from 'react'
import { LearnerContext } from './LearnerContext'
import type { LearnerHandle } from './useLearner'

export function useLayoutLearner(): LearnerHandle {
  const handle = useContext(LearnerContext)
  if (handle === undefined) {
    throw new Error('useLayoutLearner needs the signed-in layout above it')
  }
  return handle
}
