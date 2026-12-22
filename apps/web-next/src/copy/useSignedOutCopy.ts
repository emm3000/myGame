import { useContext } from 'react'
import { type SignedOutCopy, SignedOutCopyContext } from './SignedOutCopyContext'

export function useSignedOutCopy(): SignedOutCopy {
  const copy = useContext(SignedOutCopyContext)
  if (copy === undefined) {
    throw new Error('useSignedOutCopy needs the SignedOutCopyProvider above it')
  }
  return copy
}
