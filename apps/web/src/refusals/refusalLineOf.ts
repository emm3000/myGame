import type { ApiError } from '@mygame/contracts'
import type { ApiRefusal } from '../api/apiClient'
import type { FixedCopyCatalog } from '../copy/PlayerCopy'

type RefusalWithParams = Extract<ApiError, { readonly params: unknown }>

type SlotFreeRefusal = Exclude<ApiRefusal, RefusalWithParams['kind']>

const slotFreeLines: Readonly<Record<SlotFreeRefusal, (catalog: FixedCopyCatalog) => string>> = {
  InvalidCredentials: (catalog) => catalog.refusalInvalidCredentials(),
  EmailTaken: (catalog) => catalog.refusalEmailTaken(),
  WeakPassword: (catalog) => catalog.refusalWeakPassword(),
  MalformedEmail: (catalog) => catalog.refusalMalformedEmail(),
  TokenInvalid: (catalog) => catalog.refusalTokenInvalid(),
  MailNotSent: (catalog) => catalog.refusalMailNotSent(),
  LessonAlreadyStudied: (catalog) => catalog.refusalLessonAlreadyStudied(),
  ReviewNotDue: (catalog) => catalog.refusalReviewNotDue(),
  HintOnRecognition: (catalog) => catalog.refusalHintOnRecognition(),
  UnknownChoice: (catalog) => catalog.refusalUnknownChoice(),
  SentenceAwaitingGrade: (catalog) => catalog.refusalSentenceAwaitingGrade(),
  NoSentenceToGrade: (catalog) => catalog.refusalNoSentenceToGrade(),
  FrameNotShown: (catalog) => catalog.refusalFrameNotShown(),
  WordNotHeld: (catalog) => catalog.refusalWordNotHeld(),
  UnknownWord: (catalog) => catalog.refusalUnknownWord(),
  SentenceFeedbackUnavailable: (catalog) => catalog.refusalSentenceFeedbackUnavailable(),
  Unexpected: (catalog) => catalog.refusalUnexpected(),
}

const isSlotFree = (refusal: ApiRefusal): refusal is SlotFreeRefusal =>
  Object.hasOwn(slotFreeLines, refusal)

const hasParams = (error: ApiError): error is RefusalWithParams => 'params' in error

const lineWithParamsOf = (catalog: FixedCopyCatalog, error: RefusalWithParams): string => {
  switch (error.kind) {
    case 'FeedbackBudgetSpent':
      return catalog.refusalFeedbackBudgetSpent()
    case 'OwnSentenceRefused':
      return catalog.refusalOwnSentenceRefused(error.params)
    default: {
      const unhandled: never = error
      return unhandled
    }
  }
}

export function refusalLineOf(
  catalog: FixedCopyCatalog,
  refusal: ApiRefusal,
  error?: ApiError,
): string {
  if (error !== undefined && hasParams(error)) {
    return lineWithParamsOf(catalog, error)
  }
  return isSlotFree(refusal) ? slotFreeLines[refusal](catalog) : catalog.refusalUnexpected()
}
