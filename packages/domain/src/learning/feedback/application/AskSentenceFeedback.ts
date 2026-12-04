import type { DomainError } from '#DomainError'
import type { LessonCatalog } from '#learning/curriculum/domain/LessonCatalog'
import type { WordId } from '#learning/domain/Lesson'
import type { Clock } from '#platform/domain/Clock'
import type { FailureSink } from '#platform/domain/FailureSink'
import type { IdGenerator } from '#platform/domain/IdGenerator'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import type { PlayerId } from '#player/PlayerId'
import { err, ok, type Result } from '#Result'
import type { TownCatalog } from '#town/domain/TownCatalog'
import type { FeedbackRequest } from '../domain/FeedbackRequest'
import type { FeedbackRequests } from '../domain/FeedbackRequests'
import type { FeedbackStores } from '../domain/FeedbackStores'
import { feedbackWindowStartAt } from '../domain/feedbackWindowStartAt'
import { refuseOwnSentence } from '../domain/refuseOwnSentence'
import { refuseSpentFeedbackBudget } from '../domain/refuseSpentFeedbackBudget'
import type { SentenceFeedback } from '../domain/SentenceFeedback'
import type { SentenceFeedbackService } from '../domain/SentenceFeedbackService'
import { sentenceReadingOf } from '../domain/sentenceReadingOf'

export type AskSentenceFeedbackCommand = {
  readonly playerId: PlayerId
  readonly wordId: WordId
  readonly sentence: string
}

export type AskSentenceFeedbackDependencies = {
  readonly clock: Clock
  readonly ids: IdGenerator
  readonly lessons: LessonCatalog
  readonly townCatalog: TownCatalog
  readonly unitOfWork: UnitOfWork<FeedbackStores>
  readonly feedbackRequests: FeedbackRequests
  readonly sentenceFeedback: SentenceFeedbackService
  readonly failureSink: FailureSink
}

type Admission =
  | { readonly kind: 'stored'; readonly feedback: SentenceFeedback }
  | { readonly kind: 'admitted'; readonly request: FeedbackRequest }

const admitRequest = (
  command: AskSentenceFeedbackCommand,
  { clock, ids, townCatalog, unitOfWork }: AskSentenceFeedbackDependencies,
): Promise<Result<Admission, DomainError>> => {
  const reading = sentenceReadingOf(command.sentence).join(' ')
  return unitOfWork.transact<Admission, DomainError>(async ({ accounts, feedbackRequests }) => {
    const stored = await feedbackRequests.answerFor(reading)
    if (stored !== undefined) {
      return ok({ kind: 'stored', feedback: stored })
    }
    await accounts.lockPlayer(command.playerId)
    const askedAt = clock.now()
    const counted = await feedbackRequests.requestsAfter(feedbackWindowStartAt(askedAt))
    const budget = townCatalog.townSettings().feedbackBudget
    const open = refuseSpentFeedbackBudget(counted, command.playerId, budget)
    if (!open.ok) {
      return open
    }
    const request = { ...command, id: ids.newId(), reading, askedAt }
    await feedbackRequests.record(request)
    return ok({ kind: 'admitted', request })
  })
}

const askService = async (
  request: FeedbackRequest,
  { feedbackRequests, sentenceFeedback, failureSink }: AskSentenceFeedbackDependencies,
): Promise<Result<SentenceFeedback, DomainError>> => {
  const answer = await sentenceFeedback.ask(request.sentence)
  if (!answer.ok) {
    await feedbackRequests.recordEnd(request.id, { kind: 'failed', failure: answer.error.failure })
    failureSink.write(`sentence feedback failed: ${answer.error.failure}`)
    return err({ kind: 'SentenceFeedbackUnavailable' })
  }
  await feedbackRequests.recordEnd(request.id, { kind: 'answered', answer: answer.value })
  return ok(answer.value.feedback)
}

export class AskSentenceFeedback {
  constructor(private readonly dependencies: AskSentenceFeedbackDependencies) {}

  async execute(
    command: AskSentenceFeedbackCommand,
  ): Promise<Result<SentenceFeedback, DomainError>> {
    const sentence = refuseOwnSentence(command.sentence)
    if (!sentence.ok) {
      return sentence
    }
    if (this.dependencies.lessons.lessonOfWord(command.wordId) === undefined) {
      return err({ kind: 'UnknownWord', wordId: command.wordId })
    }
    const admission = await admitRequest(command, this.dependencies)
    if (!admission.ok) {
      return admission
    }
    return admission.value.kind === 'stored'
      ? ok(admission.value.feedback)
      : askService(admission.value.request, this.dependencies)
  }
}
