import { createContext } from 'react'
import type { LineLanguage } from '@/design-system/Label'
import type { Catalog } from './PlayerCopy'

export interface SignedOutCopy {
  readonly language: LineLanguage
  readonly catalog: Catalog
  readonly pickLanguage: (picked: LineLanguage) => void
}

export const SignedOutCopyContext = createContext<SignedOutCopy | undefined>(undefined)
