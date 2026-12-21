import type { RouteSittings } from '#recordSittings'
import { getHealth } from './getHealth'
import { postAuthSignOut } from './postAuthSignOut'
import { postAuthVerifyEmail } from './postAuthVerifyEmail'

export const backendSittings: Readonly<Record<string, RouteSittings>> = {
  getHealth,
  postAuthSignOut,
  postAuthVerifyEmail,
}
