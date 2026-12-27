import type { Refusal } from '@/api/sendApi'
import { formatLocalTime } from '@/time/formatLocalTime'
import type { FixedCopyCatalog } from './PlayerCopy'

type RefusalWithParams = Extract<Refusal, { readonly params: unknown }>

type BareRefusalKind = Exclude<Refusal['kind'], RefusalWithParams['kind'] | 'Unexpected'>

const bareRefusalLineOf = (catalog: FixedCopyCatalog, kind: BareRefusalKind): string => {
  switch (kind) {
    case 'InvalidCredentials':
      return catalog.refusalInvalidCredentials()
    case 'EmailTaken':
      return catalog.refusalEmailTaken()
    case 'WeakPassword':
      return catalog.refusalWeakPassword()
    case 'MalformedEmail':
      return catalog.refusalMalformedEmail()
    case 'TokenInvalid':
      return catalog.refusalTokenInvalid()
    case 'MailNotSent':
      return catalog.refusalMailNotSent()
    case 'LessonAlreadyStudied':
      return catalog.refusalLessonAlreadyStudied()
    case 'ReviewNotDue':
      return catalog.refusalReviewNotDue()
    case 'HintOnRecognition':
      return catalog.refusalHintOnRecognition()
    case 'UnknownChoice':
      return catalog.refusalUnknownChoice()
    case 'SentenceAwaitingGrade':
      return catalog.refusalSentenceAwaitingGrade()
    case 'NoSentenceToGrade':
      return catalog.refusalNoSentenceToGrade()
    case 'FrameNotShown':
      return catalog.refusalFrameNotShown()
    case 'WordNotHeld':
      return catalog.refusalWordNotHeld()
    case 'UnknownWord':
      return catalog.refusalUnknownWord()
    case 'SentenceFeedbackUnavailable':
      return catalog.refusalSentenceFeedbackUnavailable()
    case 'NotEnoughCallPhrases':
      return catalog.refusalNotEnoughCallPhrases()
    case 'UnknownCall':
      return catalog.refusalUnknownCall()
    case 'CallOver':
      return catalog.refusalCallOver()
  }
}

export function refusalLineOf(catalog: FixedCopyCatalog, refusal: Refusal): string {
  switch (refusal.kind) {
    case 'FeedbackBudgetSpent':
      return catalog.refusalFeedbackBudgetSpent()
    case 'OwnSentenceRefused':
      return catalog.refusalOwnSentenceRefused(refusal.params)
    case 'CallBudgetSpent':
      return catalog.refusalCallBudgetSpent({
        time: formatLocalTime(new Date(refusal.params.nextAt)),
      })
    case 'ReplyRefused':
      return catalog.refusalReplyRefused()
    case 'CallUnavailable':
      return catalog.refusalCallUnavailable()
    case 'Unexpected':
      return catalog.refusalUnexpected()
    default:
      return bareRefusalLineOf(catalog, refusal.kind)
  }
}
