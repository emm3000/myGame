import type { RouteSittings } from '#recordSittings'
import { getAuthSession } from './auth/getAuthSession'
import { postAuthForgotPassword } from './auth/postAuthForgotPassword'
import { postAuthResetPassword } from './auth/postAuthResetPassword'
import { postAuthSignIn } from './auth/postAuthSignIn'
import { postAuthSignInNative } from './auth/postAuthSignInNative'
import { postAuthSignOut } from './auth/postAuthSignOut'
import { postAuthSignUp } from './auth/postAuthSignUp'
import { postAuthSignUpNative } from './auth/postAuthSignUpNative'
import { postAuthVerifyEmail } from './auth/postAuthVerifyEmail'
import { postAuthVerifyEmailResend } from './auth/postAuthVerifyEmailResend'
import { getFrames } from './getFrames'
import { getHealth } from './getHealth'
import { getLearner } from './getLearner'
import { getLessonsLessonId } from './getLessonsLessonId'
import { getPlacement } from './getPlacement'
import { getReviews } from './getReviews'
import { getTextsTextId } from './getTextsTextId'
import { getWords } from './getWords'
import { postLessons } from './postLessons'
import { postPlacement } from './postPlacement'
import { postPlacementAnswers } from './postPlacementAnswers'
import { postPlacementSkip } from './postPlacementSkip'
import { postReviewsWordIdAnswer } from './postReviewsWordIdAnswer'
import { postReviewsWordIdGrade } from './postReviewsWordIdGrade'
import { postReviewsWordIdHint } from './postReviewsWordIdHint'
import { postSentenceFeedback } from './postSentenceFeedback'
import { putPlayerScaffold } from './putPlayerScaffold'

export const backendSittings: Readonly<Record<string, RouteSittings>> = {
  getAuthSession,
  getFrames,
  getHealth,
  getLearner,
  getLessonsLessonId,
  getPlacement,
  getReviews,
  getTextsTextId,
  getWords,
  postAuthForgotPassword,
  postAuthResetPassword,
  postAuthSignIn,
  postAuthSignInNative,
  postAuthSignOut,
  postAuthSignUp,
  postAuthSignUpNative,
  postAuthVerifyEmail,
  postAuthVerifyEmailResend,
  postLessons,
  postPlacement,
  postPlacementAnswers,
  postPlacementSkip,
  postReviewsWordIdAnswer,
  postReviewsWordIdGrade,
  postReviewsWordIdHint,
  postSentenceFeedback,
  putPlayerScaffold,
}
