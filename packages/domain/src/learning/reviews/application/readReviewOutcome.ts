import { readScaffold } from '#account/application/readScaffold'
import type { DomainError } from '#DomainError'
import type { PlayerId } from '#player/PlayerId'
import { err, ok, type Result } from '#Result'
import type { LessonCatalog } from '../../curriculum/domain/LessonCatalog'
import type { CardRepository } from '../../domain/CardRepository'
import type { WordId } from '../../domain/Lesson'
import type { RetainedLesson } from '../../retention/domain/RetainedLesson'
import type { AnsweredReview } from '../domain/AnsweredReview'
import type { ReviewOutcome } from '../domain/ReviewOutcome'
import type { ReviewStores } from '../domain/ReviewStores'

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

export const readReviewOutcome = async (
  { playerId, wordId }: { readonly playerId: PlayerId; readonly wordId: WordId },
  answered: AnsweredReview,
  { cards, accounts }: Pick<ReviewStores, 'cards' | 'accounts'>,
  lessons: LessonCatalog,
): Promise<Result<ReviewOutcome, DomainError>> => {
  const word = lessons.lessonOfWord(wordId)?.words.find(({ id }) => id === wordId)
  if (word === undefined) {
    return err({ kind: 'UnknownWord', wordId })
  }
  const retainedLesson = answered.kind === 'rated' ? answered.retainedLesson : undefined
  const retainedLessonWords = await readHeldWords(playerId, retainedLesson, cards, lessons)
  if (!retainedLessonWords.ok) {
    return retainedLessonWords
  }
  const scaffold = await readScaffold(playerId, accounts)
  if (!scaffold.ok) {
    return scaffold
  }
  return ok({
    answered,
    word,
    scaffold: scaffold.value,
    retainedLessonWords: retainedLessonWords.value,
  })
}
