import type { RouteSittings } from '#recordSittings'
import { getHealth } from './getHealth'
import { postAuthResetPassword } from './postAuthResetPassword'
import { postAuthSignOut } from './postAuthSignOut'
import { postAuthVerifyEmail } from './postAuthVerifyEmail'

export const backendSittings: Readonly<Record<string, RouteSittings>> = {
  getHealth,
  postAuthResetPassword,
  postAuthSignOut,
  postAuthVerifyEmail,
}
