import type { CallId } from '#learning/calls/domain/Call'
import type { ReplyFault } from '#learning/calls/domain/ReplyFault'
import type { LessonId, WordId } from '#learning/domain/Lesson'
import type { OwnSentenceFault } from '#learning/feedback/domain/OwnSentenceFault'
import type { PlayerId } from '#player/PlayerId'
import type { DurationError } from '#time/DurationError'
import type { Instant } from '#time/Instant'

export type DomainError =
  | DurationError
  | {
      readonly kind: 'InvalidMemoryCard'
      readonly field: 'step' | 'stability' | 'difficulty'
      readonly value: number
    }
  | {
      readonly kind: 'UnknownMemoryStep'
      readonly state: 'learning' | 'relearning'
      readonly step: number
    }
  | {
      readonly kind: 'ReviewBeforeLastReview'
      readonly lastReviewAt: Instant
      readonly reviewedAt: Instant
    }
  | { readonly kind: 'UnknownWord'; readonly wordId: WordId }
  | { readonly kind: 'WordNotHeld'; readonly wordId: WordId }
  | { readonly kind: 'ReviewNotDue'; readonly wordId: WordId; readonly dueAt: Instant }
  | { readonly kind: 'HintOnRecognition'; readonly wordId: WordId }
  | { readonly kind: 'UnknownChoice'; readonly wordId: WordId }
  | { readonly kind: 'SentenceAwaitingGrade'; readonly wordId: WordId }
  | { readonly kind: 'NoSentenceToGrade'; readonly wordId: WordId }
  | { readonly kind: 'FrameNotShown'; readonly wordId: WordId }
  | { readonly kind: 'LessonNotFound'; readonly lessonId: LessonId }
  | { readonly kind: 'OwnSentenceRefused'; readonly fault: OwnSentenceFault }
  | { readonly kind: 'FeedbackBudgetSpent'; readonly nextAt: Instant }
  | { readonly kind: 'SentenceFeedbackUnavailable' }
  | { readonly kind: 'NotEnoughCallPhrases' }
  | { readonly kind: 'CallBudgetSpent'; readonly nextAt: Instant }
  | { readonly kind: 'UnknownCall'; readonly callId: CallId }
  | { readonly kind: 'CallOver'; readonly callId: CallId }
  | { readonly kind: 'ReplyRefused'; readonly fault: ReplyFault }
  | {
      readonly kind: 'CallUnavailable'
      readonly resendsLeft: number
      readonly saidWordIds: ReadonlyArray<WordId>
    }
  | { readonly kind: 'UnknownBand'; readonly band: number }
  | { readonly kind: 'PlacementNotOffered' }
  | { readonly kind: 'PlacementAlreadyTaken' }
  | { readonly kind: 'PlacementBandNotAsked'; readonly band: number }
  | { readonly kind: 'InvalidPlacementAnswers'; readonly band: number }
  | { readonly kind: 'LessonAlreadyStudied'; readonly lessonId: LessonId }
  | { readonly kind: 'AccountNotFound'; readonly playerId: PlayerId }
