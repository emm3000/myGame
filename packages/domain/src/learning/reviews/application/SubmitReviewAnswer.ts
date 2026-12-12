import { readScaffold } from '#account/application/readScaffold'
import type { DomainError } from '#DomainError'
import type { MemoryTerms } from '#memory/domain/MemoryTerms'
import type { Clock } from '#platform/domain/Clock'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import type { PlayerId } from '#player/PlayerId'
import { err, ok, type Result } from '#Result'
import { mutateLearner } from '../../application/mutateLearner'
import type { BandCatalog } from '../../curriculum/domain/BandCatalog'
import type { LessonCatalog } from '../../curriculum/domain/LessonCatalog'
import type { CardRepository } from '../../domain/CardRepository'
import type { WordId } from '../../domain/Lesson'
import type { RetainedLesson } from '../../retention/domain/RetainedLesson'
import type { ReviewOutcome } from '../domain/ReviewOutcome'
import type { ReviewStores } from '../domain/ReviewStores'
import { answerReview } from './answerReview'

export type SubmitReviewAnswerCommand = {
  readonly playerId: PlayerId
  readonly wordId: WordId
  readonly answer: string
}

export type SubmitReviewAnswerDependencies = {
  readonly unitOfWork: UnitOfWork<ReviewStores>
  readonly clock: Clock
  readonly lessons: LessonCatalog & BandCatalog
  readonly memoryTerms: MemoryTerms
}

const readHeldWords = async (
  playerId: PlayerId,
  retainedLesson: RetainedLesson | undefined,
  cards: CardRepository,
  lessons: LessonCatalog,
): Promise<Result<ReadonlyArray<string>, DomainError>> => {
  const lesson =
    retainedLesson === undefined ? undefined : lessons.lessonOf(retainedLesson.lessonId)
  if (lesson === undefined) {
    return ok([])
  }
  const held = await cards.cardsOf(playerId)
  if (!held.ok) {
    return held
  }
  const heldWordIds = new Set(held.value.map(({ wordId }) => wordId))
  return ok(
    lesson.words
      .filter(({ id }) => heldWordIds.has(id))
      .map(({ acceptedForms }) => acceptedForms[0]),
  )
}

export class SubmitReviewAnswer {
  constructor(private readonly dependencies: SubmitReviewAnswerDependencies) {}

  async execute({
    playerId,
    wordId,
    answer,
  }: SubmitReviewAnswerCommand): Promise<Result<ReviewOutcome, DomainError>> {
    const { unitOfWork, clock, lessons, memoryTerms } = this.dependencies
    return mutateLearner(
      playerId,
      async (stores) => {
        const answered = await answerReview(
          { playerId, wordId, answer },
          {
            cards: stores.cards,
            pendingReviews: stores.pendingReviews,
            reviewLog: stores.reviewLog,
            lessons,
            bands: lessons,
            bandStarts: stores.bandStarts,
            clock,
            terms: memoryTerms,
            retainedLessons: stores.retainedLessons,
          },
        )
        if (!answered.ok) {
          return answered
        }
        const word = lessons.lessonOfWord(wordId)?.words.find(({ id }) => id === wordId)
        if (word === undefined) {
          return err({ kind: 'UnknownWord', wordId })
        }
        const retainedLesson =
          answered.value.kind === 'rated' ? answered.value.retainedLesson : undefined
        const retainedLessonWords = await readHeldWords(
          playerId,
          retainedLesson,
          stores.cards,
          lessons,
        )
        if (!retainedLessonWords.ok) {
          return retainedLessonWords
        }
        const scaffold = await readScaffold(playerId, stores.accounts)
        if (!scaffold.ok) {
          return scaffold
        }
        return ok({
          answered: answered.value,
          word,
          scaffold: scaffold.value,
          retainedLessonWords: retainedLessonWords.value,
        })
      },
      unitOfWork,
    )
  }
}
