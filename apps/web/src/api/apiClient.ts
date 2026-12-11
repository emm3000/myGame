import {
  type ApiError,
  type ApiErrorKind,
  ApiErrorSchema,
  type CallJobBack,
  type CleanUpQuote,
  CleanUpQuoteSchema,
  type ForgotPasswordRequest,
  type FoundTown,
  type HoldoutCheckAnswers,
  type HoldoutCheckRequest,
  type HoldoutChecks,
  HoldoutChecksSchema,
  type JobQuote,
  JobQuoteSchema,
  type KeepGoingFrames,
  KeepGoingFramesSchema,
  type LearnerOverview,
  LearnerOverviewSchema,
  type MarkTipSeen,
  type OpenText,
  OpenTextSchema,
  type PlaceHiringOrder,
  type BuildingKind as PlaceKind,
  type Placement,
  type PlacementAnswers,
  PlacementSchema,
  type Player,
  PlayerSchema,
  type RegionMap,
  RegionMapSchema,
  type Report,
  ReportSchema,
  type ResetPasswordRequest,
  type ReviewAnswer,
  type ReviewAnswerRequest,
  ReviewAnswerSchema,
  type ReviewHint,
  ReviewHintSchema,
  type Reviews,
  ReviewsSchema,
  type Scaffold,
  type ScaffoldChange,
  type SendCleanUp,
  type SendJob,
  type SignInRequest,
  type SignUpRequest,
  type StartBuildingWork,
  type StartLessonRequest,
  type StopBuildingWork,
  type StopHiringOrder,
  type TipKind,
  type TownNewsItems,
  TownNewsItemsSchema,
  type TownOverview,
  TownOverviewSchema,
  type VerifyEmailRequest,
} from '@mygame/contracts'
import type { ZodType } from 'zod'

export type ApiRefusal = ApiErrorKind | 'Unexpected'

export type ApiOutcome<T> =
  | { readonly ok: true; readonly value: T }
  | { readonly ok: false; readonly refusal: ApiRefusal; readonly error?: ApiError | undefined }

export interface ApiClient {
  signUp(request: SignUpRequest): Promise<ApiOutcome<Player>>
  signIn(request: SignInRequest): Promise<ApiOutcome<Player>>
  signOut(): Promise<ApiOutcome<undefined>>
  currentPlayer(): Promise<Player | 'unreachable' | undefined>
  changeScaffold(scaffold: Scaffold): Promise<ApiOutcome<Player>>
  town(): Promise<ApiOutcome<TownOverview>>
  learner(): Promise<ApiOutcome<LearnerOverview>>
  townNews(): Promise<ApiOutcome<TownNewsItems>>
  text(textId: string): Promise<ApiOutcome<TextRead>>
  keepGoingFrames(): Promise<ApiOutcome<KeepGoingFrames>>
  foundTown(name: string): Promise<ApiOutcome<TownOverview>>
  startBuildingWork(place: PlaceKind): Promise<ApiOutcome<TownOverview>>
  stopBuildingWork(target: StopBuildingWork): Promise<ApiOutcome<TownOverview>>
  placeHiringOrder(order: PlaceHiringOrder): Promise<ApiOutcome<TownOverview>>
  stopHiringOrder(target: StopHiringOrder): Promise<ApiOutcome<TownOverview>>
  regionMap(area?: number): Promise<ApiOutcome<RegionMap>>
  quoteJob(job: SendJob): Promise<ApiOutcome<JobQuote>>
  sendJob(job: SendJob): Promise<ApiOutcome<TownOverview>>
  callJobBack(target: CallJobBack): Promise<ApiOutcome<TownOverview>>
  quoteCleanUp(cleanUp: SendCleanUp): Promise<ApiOutcome<CleanUpQuote>>
  sendCleanUp(cleanUp: SendCleanUp): Promise<ApiOutcome<TownOverview>>
  startLesson(lessonId: string): Promise<ApiOutcome<LearnerOverview>>
  startTownLesson(lessonId: string): Promise<ApiOutcome<TownOverview>>
  stopLesson(lessonId: string): Promise<ApiOutcome<TownOverview>>
  reviews(): Promise<ApiOutcome<Reviews>>
  reviewHint(wordId: string): Promise<ApiOutcome<ReviewHint>>
  answerReview(answer: AnsweredReview): Promise<ApiOutcome<ReviewAnswer>>
  placement(): Promise<ApiOutcome<Placement>>
  beginPlacement(): Promise<ApiOutcome<Placement>>
  skipPlacement(): Promise<ApiOutcome<Placement>>
  answerPlacement(answers: PlacementAnswers): Promise<ApiOutcome<Placement>>
  holdoutChecks(): Promise<ApiOutcome<HoldoutChecks>>
  beginHoldoutCheck(check: HoldoutCheckRequest): Promise<HoldoutCheckChange>
  skipHoldoutCheck(check: HoldoutCheckRequest): Promise<HoldoutCheckChange>
  answerHoldoutCheck(
    check: HoldoutCheckRequest,
    answers: HoldoutCheckAnswers,
  ): Promise<HoldoutCheckChange>
  report(): Promise<ApiOutcome<Report>>
  closeReport(readAt: Report['readAt']): Promise<ApiRefusal | undefined>
  markTipSeen(tip: TipKind): Promise<ApiRefusal | undefined>
  dismissGuidance(): Promise<ApiRefusal | undefined>
  verifyEmail(token: string): Promise<ApiRefusal | undefined>
  resendVerification(): Promise<ApiRefusal | undefined>
  forgotPassword(email: string): Promise<ApiRefusal | undefined>
  resetPassword(request: ResetPasswordRequest): Promise<ApiRefusal | undefined>
}

export type TextRead =
  | { readonly kind: 'open'; readonly text: OpenText }
  | { readonly kind: 'notOpen' }

export type HoldoutCheckRefusal = 'notOpen' | 'invalidRequest'

export type HoldoutCheckChange =
  | { readonly kind: 'changed'; readonly checks: HoldoutChecks }
  | { readonly kind: 'refused'; readonly refusal: HoldoutCheckRefusal }
  | { readonly kind: 'unreachable' }

export interface AnsweredReview {
  readonly wordId: string
  readonly answer: string
}

const unexpected: ApiOutcome<never> = { ok: false, refusal: 'Unexpected' }

const refusalOf = async (response: Response): Promise<ApiOutcome<never>> => {
  const parsed = ApiErrorSchema.safeParse(await response.json().catch(() => undefined))
  return parsed.success ? { ok: false, refusal: parsed.data.kind, error: parsed.data } : unexpected
}

const refusalKindOf = async (response: Response): Promise<ApiRefusal> => {
  const outcome = await refusalOf(response)
  return outcome.ok ? 'Unexpected' : outcome.refusal
}

const bodyOf = async <T>(response: Response, schema: ZodType<T>): Promise<ApiOutcome<T>> => {
  if (!response.ok) {
    return refusalOf(response)
  }
  const parsed = schema.safeParse(await response.json().catch(() => undefined))
  return parsed.success ? { ok: true, value: parsed.data } : unexpected
}

const refusalOrNothing = async (
  response: Response | undefined,
): Promise<ApiRefusal | undefined> => {
  if (response === undefined) {
    return 'Unexpected'
  }
  return response.ok ? undefined : refusalKindOf(response)
}

const notOpen: ApiOutcome<TextRead> = { ok: true, value: { kind: 'notOpen' } }

const textReadOf = async (response: Response): Promise<ApiOutcome<TextRead>> => {
  if (response.status === 404) {
    const refusal = await refusalKindOf(response)
    return refusal === 'Unexpected' ? notOpen : { ok: false, refusal }
  }
  const outcome = await bodyOf(response, OpenTextSchema)
  return outcome.ok ? { ok: true, value: { kind: 'open', text: outcome.value } } : outcome
}

const playerOf = (response: Response): Promise<ApiOutcome<Player>> => bodyOf(response, PlayerSchema)

const holdoutCheckRefusals: Readonly<Partial<Record<number, HoldoutCheckRefusal>>> = {
  400: 'invalidRequest',
  409: 'notOpen',
}

const holdoutCheckChangeOf = async (
  response: Response | undefined,
): Promise<HoldoutCheckChange> => {
  if (response === undefined) {
    return { kind: 'unreachable' }
  }
  const refusal = holdoutCheckRefusals[response.status]
  if (refusal !== undefined) {
    return { kind: 'refused', refusal }
  }
  const outcome = await bodyOf(response, HoldoutChecksSchema)
  return outcome.ok ? { kind: 'changed', checks: outcome.value } : { kind: 'unreachable' }
}

const holdoutCheckPathOf = ({ band, week }: HoldoutCheckRequest): string =>
  `/holdout-checks/${band}/${week}`

export const createApiClient = (baseUrl: string): ApiClient => {
  const send = (path: string, init: RequestInit): Promise<Response | undefined> =>
    fetch(`${baseUrl}${path}`, { credentials: 'same-origin', ...init }).catch(() => undefined)

  const postJson = (path: string, body: unknown): Promise<Response | undefined> =>
    send(path, {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify(body),
    })

  return {
    signUp: async (request) => {
      const response = await postJson('/auth/sign-up', request)
      return response === undefined ? unexpected : playerOf(response)
    },
    signIn: async (request) => {
      const response = await postJson('/auth/sign-in', request)
      return response === undefined ? unexpected : playerOf(response)
    },
    signOut: async () => {
      const response = await send('/auth/sign-out', { method: 'POST' })
      if (response === undefined) {
        return unexpected
      }
      return response.ok || response.status === 401 ? { ok: true, value: undefined } : unexpected
    },
    currentPlayer: async () => {
      const response = await send('/auth/session', { method: 'GET' })
      if (response === undefined) {
        return 'unreachable'
      }
      if (response.status === 401) {
        return undefined
      }
      const outcome = await playerOf(response)
      return outcome.ok ? outcome.value : 'unreachable'
    },
    changeScaffold: async (scaffold) => {
      const request: ScaffoldChange = { scaffold }
      const response = await send('/player/scaffold', {
        method: 'PUT',
        headers: { 'content-type': 'application/json' },
        body: JSON.stringify(request),
      })
      return response === undefined ? unexpected : playerOf(response)
    },
    town: async () => {
      const response = await send('/town', { method: 'GET' })
      return response === undefined ? unexpected : bodyOf(response, TownOverviewSchema)
    },
    learner: async () => {
      const response = await send('/learner', { method: 'GET' })
      return response === undefined ? unexpected : bodyOf(response, LearnerOverviewSchema)
    },
    townNews: async () => {
      const response = await send('/town/news', { method: 'GET' })
      return response === undefined ? unexpected : bodyOf(response, TownNewsItemsSchema)
    },
    text: async (textId) => {
      const response = await send(`/town/texts/${encodeURIComponent(textId)}`, { method: 'GET' })
      return response === undefined ? unexpected : textReadOf(response)
    },
    keepGoingFrames: async () => {
      const response = await send('/town/frames', { method: 'GET' })
      return response === undefined ? unexpected : bodyOf(response, KeepGoingFramesSchema)
    },
    foundTown: async (name) => {
      const request: FoundTown = { name }
      const response = await postJson('/town', request)
      return response === undefined ? unexpected : bodyOf(response, TownOverviewSchema)
    },
    startBuildingWork: async (building) => {
      const request: StartBuildingWork = { building }
      const response = await postJson('/town/work', request)
      return response === undefined ? unexpected : bodyOf(response, TownOverviewSchema)
    },
    stopBuildingWork: async ({ building, level }) => {
      const response = await send(`/town/work/${building}/${level}`, { method: 'DELETE' })
      return response === undefined ? unexpected : bodyOf(response, TownOverviewSchema)
    },
    placeHiringOrder: async (order) => {
      const response = await postJson('/town/hiring', order)
      return response === undefined ? unexpected : bodyOf(response, TownOverviewSchema)
    },
    stopHiringOrder: async ({ hire, startedAt }) => {
      const response = await send(`/town/hiring/${hire}/${encodeURIComponent(startedAt)}`, {
        method: 'DELETE',
      })
      return response === undefined ? unexpected : bodyOf(response, TownOverviewSchema)
    },
    regionMap: async (area) => {
      const path = area === undefined ? '/town/map' : `/town/map/${area}`
      const response = await send(path, { method: 'GET' })
      return response === undefined ? unexpected : bodyOf(response, RegionMapSchema)
    },
    quoteJob: async (job) => {
      const response = await postJson('/town/jobs/quote', job)
      return response === undefined ? unexpected : bodyOf(response, JobQuoteSchema)
    },
    sendJob: async (job) => {
      const response = await postJson('/town/jobs', job)
      return response === undefined ? unexpected : bodyOf(response, TownOverviewSchema)
    },
    callJobBack: async ({ sentAt }) => {
      const response = await send(`/town/jobs/${encodeURIComponent(sentAt)}/call-back`, {
        method: 'POST',
      })
      return response === undefined ? unexpected : bodyOf(response, TownOverviewSchema)
    },
    quoteCleanUp: async (cleanUp) => {
      const response = await postJson('/town/clean-ups/quote', cleanUp)
      return response === undefined ? unexpected : bodyOf(response, CleanUpQuoteSchema)
    },
    sendCleanUp: async (cleanUp) => {
      const response = await postJson('/town/clean-ups', cleanUp)
      return response === undefined ? unexpected : bodyOf(response, TownOverviewSchema)
    },
    startLesson: async (lessonId) => {
      const request: StartLessonRequest = { lessonId }
      const response = await postJson('/lessons', request)
      return response === undefined ? unexpected : bodyOf(response, LearnerOverviewSchema)
    },
    startTownLesson: async (lessonId) => {
      const request: StartLessonRequest = { lessonId }
      const response = await postJson('/town/lessons', request)
      return response === undefined ? unexpected : bodyOf(response, TownOverviewSchema)
    },
    stopLesson: async (lessonId) => {
      const response = await send(`/town/lessons/${encodeURIComponent(lessonId)}`, {
        method: 'DELETE',
      })
      return response === undefined ? unexpected : bodyOf(response, TownOverviewSchema)
    },
    reviews: async () => {
      const response = await send('/reviews', { method: 'GET' })
      return response === undefined ? unexpected : bodyOf(response, ReviewsSchema)
    },
    reviewHint: async (wordId) => {
      const response = await send(`/reviews/${encodeURIComponent(wordId)}/hint`, {
        method: 'POST',
      })
      return response === undefined ? unexpected : bodyOf(response, ReviewHintSchema)
    },
    answerReview: async ({ wordId, answer }) => {
      const request: ReviewAnswerRequest = { answer }
      const response = await postJson(`/reviews/${encodeURIComponent(wordId)}/answer`, request)
      return response === undefined ? unexpected : bodyOf(response, ReviewAnswerSchema)
    },
    placement: async () => {
      const response = await send('/placement', { method: 'GET' })
      return response === undefined ? unexpected : bodyOf(response, PlacementSchema)
    },
    beginPlacement: async () => {
      const response = await send('/placement', { method: 'POST' })
      return response === undefined ? unexpected : bodyOf(response, PlacementSchema)
    },
    skipPlacement: async () => {
      const response = await send('/placement/skip', { method: 'POST' })
      return response === undefined ? unexpected : bodyOf(response, PlacementSchema)
    },
    answerPlacement: async (answers) => {
      const response = await postJson('/placement/answers', answers)
      return response === undefined ? unexpected : bodyOf(response, PlacementSchema)
    },
    holdoutChecks: async () => {
      const response = await send('/holdout-checks', { method: 'GET' })
      return response === undefined ? unexpected : bodyOf(response, HoldoutChecksSchema)
    },
    beginHoldoutCheck: async (check) =>
      holdoutCheckChangeOf(await send(holdoutCheckPathOf(check), { method: 'POST' })),
    skipHoldoutCheck: async (check) =>
      holdoutCheckChangeOf(await send(`${holdoutCheckPathOf(check)}/skip`, { method: 'POST' })),
    answerHoldoutCheck: async (check, answers) =>
      holdoutCheckChangeOf(await postJson(`${holdoutCheckPathOf(check)}/answers`, answers)),
    report: async () => {
      const response = await send('/report', { method: 'GET' })
      return response === undefined ? unexpected : bodyOf(response, ReportSchema)
    },
    closeReport: async (readAt) =>
      refusalOrNothing(
        await send(`/report/close?readAt=${encodeURIComponent(readAt)}`, { method: 'POST' }),
      ),
    markTipSeen: async (tip) => {
      const request: MarkTipSeen = { tip }
      return refusalOrNothing(await send(`/town/tips/${request.tip}`, { method: 'POST' }))
    },
    dismissGuidance: async () =>
      refusalOrNothing(await send('/town/guidance/dismissal', { method: 'POST' })),
    verifyEmail: async (token) => {
      const request: VerifyEmailRequest = { token }
      return refusalOrNothing(await postJson('/auth/verify-email', request))
    },
    resendVerification: async () =>
      refusalOrNothing(await send('/auth/verify-email/resend', { method: 'POST' })),
    forgotPassword: async (email) => {
      const request: ForgotPasswordRequest = { email }
      return refusalOrNothing(await postJson('/auth/forgot-password', request))
    },
    resetPassword: async (request) =>
      refusalOrNothing(await postJson('/auth/reset-password', request)),
  }
}
