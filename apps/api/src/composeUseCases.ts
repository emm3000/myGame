import {
  AnswerPlacement,
  type AnswerPlacementDependencies,
  AskSentenceFeedback,
  type AskSentenceFeedbackDependencies,
  BeginPlacement,
  type BeginPlacementDependencies,
  FoundTown,
  type FoundTownDependencies,
  MarkTipSeen,
  type MarkTipSeenDependencies,
  PlaceHiringOrder,
  type PlaceHiringOrderDependencies,
  ReadChromePhase,
  type ReadChromePhaseDependencies,
  ReadLearnerSnapshot,
  type ReadLearnerSnapshotDependencies,
  ReadPlacement,
  type ReadPlacementDependencies,
  RequestPasswordReset,
  type RequestPasswordResetDependencies,
  RequestReviewHint,
  type RequestReviewHintDependencies,
  ResendVerificationMail,
  type ResendVerificationMailDependencies,
  ResetPassword,
  type ResetPasswordDependencies,
  ResolveCurrentTown,
  type ResolveCurrentTownDependencies,
  ResolveTownNews,
  type ResolveTownNewsDependencies,
  ServeDueReviews,
  type ServeDueReviewsDependencies,
  ServeReport,
  type ServeReportDependencies,
  SignIn,
  type SignInDependencies,
  SignUp,
  type SignUpDependencies,
  SkipPlacement,
  type SkipPlacementDependencies,
  StartBuildingWork,
  type StartBuildingWorkDependencies,
  StartLesson,
  type StartLessonDependencies,
  StopBuildingWork,
  type StopBuildingWorkDependencies,
  StopHiringOrder,
  type StopHiringOrderDependencies,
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
  FoundTownDependencies &
  ReadLearnerSnapshotDependencies &
  ResolveCurrentTownDependencies &
  StartBuildingWorkDependencies &
  StopBuildingWorkDependencies &
  PlaceHiringOrderDependencies &
  StopHiringOrderDependencies &
  StartLessonDependencies &
  ResolveTownNewsDependencies &
  MarkTipSeenDependencies &
  ReadPlacementDependencies &
  BeginPlacementDependencies &
  SkipPlacementDependencies &
  AnswerPlacementDependencies &
  ServeDueReviewsDependencies &
  RequestReviewHintDependencies &
  SubmitReviewAnswerDependencies &
  SubmitSentenceGradeDependencies &
  ServeReportDependencies &
  AskSentenceFeedbackDependencies

export type UseCases = {
  readonly signUp: SignUp
  readonly signIn: SignIn
  readonly verifyEmail: VerifyEmail
  readonly resendVerificationMail: ResendVerificationMail
  readonly requestPasswordReset: RequestPasswordReset
  readonly resetPassword: ResetPassword
  readonly readChromePhase: ReadChromePhase
  readonly foundTown: FoundTown
  readonly readLearnerSnapshot: ReadLearnerSnapshot
  readonly resolveCurrentTown: ResolveCurrentTown
  readonly startBuildingWork: StartBuildingWork
  readonly stopBuildingWork: StopBuildingWork
  readonly placeHiringOrder: PlaceHiringOrder
  readonly stopHiringOrder: StopHiringOrder
  readonly startLesson: StartLesson
  readonly resolveTownNews: ResolveTownNews
  readonly markTipSeen: MarkTipSeen
  readonly readPlacement: ReadPlacement
  readonly beginPlacement: BeginPlacement
  readonly skipPlacement: SkipPlacement
  readonly answerPlacement: AnswerPlacement
  readonly serveDueReviews: ServeDueReviews
  readonly requestReviewHint: RequestReviewHint
  readonly submitReviewAnswer: SubmitReviewAnswer
  readonly submitSentenceGrade: SubmitSentenceGrade
  readonly serveReport: ServeReport
  readonly askSentenceFeedback: AskSentenceFeedback
}

export const composeUseCases = (adapters: UseCaseDependencies): UseCases => ({
  signUp: new SignUp(adapters),
  signIn: new SignIn(adapters),
  verifyEmail: new VerifyEmail(adapters),
  resendVerificationMail: new ResendVerificationMail(adapters),
  requestPasswordReset: new RequestPasswordReset(adapters),
  resetPassword: new ResetPassword(adapters),
  readChromePhase: new ReadChromePhase(adapters),
  foundTown: new FoundTown(adapters),
  readLearnerSnapshot: new ReadLearnerSnapshot(adapters),
  resolveCurrentTown: new ResolveCurrentTown(adapters),
  startBuildingWork: new StartBuildingWork(adapters),
  stopBuildingWork: new StopBuildingWork(adapters),
  placeHiringOrder: new PlaceHiringOrder(adapters),
  stopHiringOrder: new StopHiringOrder(adapters),
  startLesson: new StartLesson(adapters),
  resolveTownNews: new ResolveTownNews(adapters),
  markTipSeen: new MarkTipSeen(adapters),
  readPlacement: new ReadPlacement(adapters),
  beginPlacement: new BeginPlacement(adapters),
  skipPlacement: new SkipPlacement(adapters),
  answerPlacement: new AnswerPlacement(adapters),
  serveDueReviews: new ServeDueReviews(adapters),
  requestReviewHint: new RequestReviewHint(adapters),
  submitReviewAnswer: new SubmitReviewAnswer(adapters),
  submitSentenceGrade: new SubmitSentenceGrade(adapters),
  serveReport: new ServeReport(adapters),
  askSentenceFeedback: new AskSentenceFeedback(adapters),
})
