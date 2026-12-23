import type { Refusal } from '@/api/sendApi'

export type RefusalPlace = 'email' | 'password' | 'form'

export function placeOf({ kind }: Refusal): RefusalPlace {
  if (kind === 'EmailTaken' || kind === 'MalformedEmail') {
    return 'email'
  }
  return kind === 'WeakPassword' ? 'password' : 'form'
}
