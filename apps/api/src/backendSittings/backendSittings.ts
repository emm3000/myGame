import type { RouteSittings } from '#recordSittings'
import { getAuthSession } from './getAuthSession'
import { getHealth } from './getHealth'
import { postAuthResetPassword } from './postAuthResetPassword'
import { postAuthSignOut } from './postAuthSignOut'
import { postAuthVerifyEmail } from './postAuthVerifyEmail'
import { postAuthVerifyEmailResend } from './postAuthVerifyEmailResend'
import { putPlayerScaffold } from './putPlayerScaffold'

export const backendSittings: Readonly<Record<string, RouteSittings>> = {
  getAuthSession,
  getHealth,
  postAuthResetPassword,
  postAuthSignOut,
  postAuthVerifyEmail,
  postAuthVerifyEmailResend,
  putPlayerScaffold,
}
