import type { ScriptedSitting } from '#recordSittings'
import { getHealth } from './getHealth'
import { postAuthSignOut } from './postAuthSignOut'
import { postAuthVerifyEmail } from './postAuthVerifyEmail'

export const backendSittings: Readonly<Record<string, ReadonlyArray<ScriptedSitting>>> = {
  getHealth,
  postAuthSignOut,
  postAuthVerifyEmail,
}
