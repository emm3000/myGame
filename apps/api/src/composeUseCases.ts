import {
  AnswerCall,
  type AnswerCallDependencies,
  AnswerPlacement,
  type AnswerPlacementDependencies,
  AskSentenceFeedback,
  type AskSentenceFeedbackDependencies,
  BeginPlacement,
  type BeginPlacementDependencies,
  ReadCallOffer,
  type ReadCallOfferDependencies,
  ReadChromePhase,
  type ReadChromePhaseDependencies,
  ReadLearnerSnapshot,
  type ReadLearnerSnapshotDependencies,
  ReadLearnerWords,
  type ReadLearnerWordsDependencies,
  ReadPlacement,
  type ReadPlacementDependencies,
  ReplyToCaller,
  type ReplyToCallerDependencies,
  RequestPasswordReset,
  type RequestPasswordResetDependencies,
  RequestReviewHint,
  type RequestReviewHintDependencies,
  ResendVerificationMail,
  type ResendVerificationMailDependencies,
  ResetPassword,
  type ResetPasswordDependencies,
  ServeDueReviews,
  type ServeDueReviewsDependencies,
  SignIn,
  type SignInDependencies,
  SignUp,
  type SignUpDependencies,
  SkipPlacement,
  type SkipPlacementDependencies,
  StartLesson,
  type StartLessonDependencies,
  SubmitReviewAnswer,
  type SubmitReviewAnswerDependencies,
  SubmitSentenceGrade,
  type SubmitSentenceGradeDependencies,
  VerifyEmail,
  type VerifyEmailDependencies,
} from '@mygame/domain'

export type UseCaseDependencies = SignUpDependencies &
  SignInDependencies &
  VerifyEmailDependencies &
  ResendVerificationMailDependencies &
  RequestPasswordResetDependencies &
  ResetPasswordDependencies &
  ReadChromePhaseDependencies &
  ReadLearnerSnapshotDependencies &
  ReadLearnerWordsDependencies &
  StartLessonDependencies &
  ReadPlacementDependencies &
  BeginPlacementDependencies &
  SkipPlacementDependencies &
  AnswerPlacementDependencies &
  ServeDueReviewsDependencies &
  RequestReviewHintDependencies &
  SubmitReviewAnswerDependencies &
  SubmitSentenceGradeDependencies &
  AskSentenceFeedbackDependencies &
  ReadCallOfferDependencies &
  AnswerCallDependencies &
  ReplyToCallerDependencies

export type UseCases = {
  readonly signUp: SignUp
  readonly signIn: SignIn
  readonly verifyEmail: VerifyEmail
  readonly resendVerificationMail: ResendVerificationMail
  readonly requestPasswordReset: RequestPasswordReset
  readonly resetPassword: ResetPassword
  readonly readChromePhase: ReadChromePhase
  readonly readLearnerSnapshot: ReadLearnerSnapshot
  readonly readLearnerWords: ReadLearnerWords
  readonly startLesson: StartLesson
  readonly readPlacement: ReadPlacement
  readonly beginPlacement: BeginPlacement
  readonly skipPlacement: SkipPlacement
  readonly answerPlacement: AnswerPlacement
  readonly serveDueReviews: ServeDueReviews
  readonly requestReviewHint: RequestReviewHint
  readonly submitReviewAnswer: SubmitReviewAnswer
  readonly submitSentenceGrade: SubmitSentenceGrade
  readonly askSentenceFeedback: AskSentenceFeedback
  readonly readCallOffer: ReadCallOffer
  readonly answerCall: AnswerCall
  readonly replyToCaller: ReplyToCaller
}

export const composeUseCases = (adapters: UseCaseDependencies): UseCases => ({
  signUp: new SignUp(adapters),
  signIn: new SignIn(adapters),
  verifyEmail: new VerifyEmail(adapters),
  resendVerificationMail: new ResendVerificationMail(adapters),
  requestPasswordReset: new RequestPasswordReset(adapters),
  resetPassword: new ResetPassword(adapters),
  readChromePhase: new ReadChromePhase(adapters),
  readLearnerSnapshot: new ReadLearnerSnapshot(adapters),
  readLearnerWords: new ReadLearnerWords(adapters),
  startLesson: new StartLesson(adapters),
  readPlacement: new ReadPlacement(adapters),
  beginPlacement: new BeginPlacement(adapters),
  skipPlacement: new SkipPlacement(adapters),
  answerPlacement: new AnswerPlacement(adapters),
  serveDueReviews: new ServeDueReviews(adapters),
  requestReviewHint: new RequestReviewHint(adapters),
  submitReviewAnswer: new SubmitReviewAnswer(adapters),
  submitSentenceGrade: new SubmitSentenceGrade(adapters),
  askSentenceFeedback: new AskSentenceFeedback(adapters),
  readCallOffer: new ReadCallOffer(adapters),
  answerCall: new AnswerCall(adapters),
  replyToCaller: new ReplyToCaller(adapters),
})
