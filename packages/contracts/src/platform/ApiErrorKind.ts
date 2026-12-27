import { z } from 'zod'

export const ApiErrorKindSchema = z.enum([
  'InvalidCredentials',
  'EmailTaken',
  'WeakPassword',
  'MalformedEmail',
  'TokenInvalid',
  'MailNotSent',
  'LessonAlreadyStudied',
  'ReviewNotDue',
  'HintOnRecognition',
  'UnknownChoice',
  'SentenceAwaitingGrade',
  'NoSentenceToGrade',
  'FrameNotShown',
  'WordNotHeld',
  'UnknownWord',
  'OwnSentenceRefused',
  'FeedbackBudgetSpent',
  'SentenceFeedbackUnavailable',
  'NotEnoughCallPhrases',
  'CallBudgetSpent',
  'UnknownCall',
  'CallOver',
  'ReplyRefused',
  'CallUnavailable',
])

export type ApiErrorKind = z.infer<typeof ApiErrorKindSchema>
