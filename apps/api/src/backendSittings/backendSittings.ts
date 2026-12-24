import type { RouteSittings } from '#recordSittings'
import { getAuthSession } from './getAuthSession'
import { getFrames } from './getFrames'
import { getHealth } from './getHealth'
import { getLearner } from './getLearner'
import { getLessonsLessonId } from './getLessonsLessonId'
import { getPlacement } from './getPlacement'
import { getReviews } from './getReviews'
import { getTextsTextId } from './getTextsTextId'
import { getWords } from './getWords'
import { postAuthForgotPassword } from './postAuthForgotPassword'
import { postAuthResetPassword } from './postAuthResetPassword'
import { postAuthSignIn } from './postAuthSignIn'
import { postAuthSignInNative } from './postAuthSignInNative'
import { postAuthSignOut } from './postAuthSignOut'
import { postAuthSignUp } from './postAuthSignUp'
import { postAuthSignUpNative } from './postAuthSignUpNative'
import { postAuthVerifyEmail } from './postAuthVerifyEmail'
import { postAuthVerifyEmailResend } from './postAuthVerifyEmailResend'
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
