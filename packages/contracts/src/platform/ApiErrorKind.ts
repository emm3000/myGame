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
  'TownNotFound',
  'PlayerAlreadyHoldsTown',
  'BlankTownName',
  'WaitingListFull',
  'NotEnoughPeople',
  'NotEnoughWords',
  'NotEnoughResources',
  'TopLevelReached',
  'BuildingWorkNotFound',
  'OwnSentenceRefused',
  'FeedbackBudgetSpent',
  'SentenceFeedbackUnavailable',
])

export type ApiErrorKind = z.infer<typeof ApiErrorKindSchema>
