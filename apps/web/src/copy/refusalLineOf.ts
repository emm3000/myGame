import type { Refusal } from '@/api/sendApi'
import type { FixedCopyCatalog } from './PlayerCopy'

export function refusalLineOf(catalog: FixedCopyCatalog, refusal: Refusal): string {
  switch (refusal.kind) {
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
    case 'FeedbackBudgetSpent':
      return catalog.refusalFeedbackBudgetSpent()
    case 'OwnSentenceRefused':
      return catalog.refusalOwnSentenceRefused(refusal.params)
    case 'Unexpected':
      return catalog.refusalUnexpected()
  }
}
