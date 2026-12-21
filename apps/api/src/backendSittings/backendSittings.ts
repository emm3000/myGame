import type { RouteSittings } from '#recordSittings'
import { getAuthSession } from './getAuthSession'
import { getHealth } from './getHealth'
import { postAuthResetPassword } from './postAuthResetPassword'
import { postAuthSignIn } from './postAuthSignIn'
import { postAuthSignInNative } from './postAuthSignInNative'
import { postAuthSignOut } from './postAuthSignOut'
import { postAuthSignUp } from './postAuthSignUp'
import { postAuthSignUpNative } from './postAuthSignUpNative'
import { postAuthVerifyEmail } from './postAuthVerifyEmail'
import { postAuthVerifyEmailResend } from './postAuthVerifyEmailResend'
import { putPlayerScaffold } from './putPlayerScaffold'

export const backendSittings: Readonly<Record<string, RouteSittings>> = {
  getAuthSession,
  getHealth,
  postAuthResetPassword,
  postAuthSignIn,
  postAuthSignInNative,
  postAuthSignOut,
  postAuthSignUp,
  postAuthSignUpNative,
  postAuthVerifyEmail,
  postAuthVerifyEmailResend,
  putPlayerScaffold,
}
