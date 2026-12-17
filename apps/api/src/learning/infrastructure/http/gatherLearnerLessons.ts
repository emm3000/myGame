import type { LessonLibrary } from '@mygame/domain'
import {
  type Band,
  type FrameLearner,
  type HeldCard,
  heldCardsOf,
  holdsLessonCards,
  isLessonPlacedOut,
  type KeepGoingSpans,
  type LearnerSnapshot,
  type LessonWord,
  readingFrameOf,
  type ShelvedLesson,
  type WordId,
  type WordStanding,
  type WordSupport,
  wordStandingOf,
  wordSupportOf,
} from '@mygame/domain'

export type LearnerLessonWordView = {
  readonly wordId: WordId
  readonly word: string | null
  readonly standing: WordStanding
  readonly reading: { readonly word: string; readonly frame: KeepGoingSpans } | null
  readonly support: WordSupport
}

export type LearnerLessonView = {
  readonly lesson: ShelvedLesson
  readonly isStudied: boolean
  readonly isRetained: boolean
  readonly words: ReadonlyArray<LearnerLessonWordView>
  readonly enteringWordCount: number
}

const isReadable = (held: HeldCard | undefined): boolean =>
  held !== undefined && held.card.stored.lastReviewAt === null

type LessonWordLearner = FrameLearner & {
  readonly keptWordIds: ReadonlySet<WordId>
}

const wordViewOf = (
  word: LessonWord,
  isPlacedOut: boolean,
  learner: LessonWordLearner,
): LearnerLessonWordView => {
  const held = learner.cards.get(word.id)
  return {
    wordId: word.id,
    word: learner.keptWordIds.has(word.id) ? null : word.acceptedForms[0],
    standing: wordStandingOf(held),
    reading: isReadable(held)
      ? { word: word.acceptedForms[0], frame: readingFrameOf(word, learner) }
      : null,
    support: wordSupportOf(word, held, isPlacedOut, learner.scaffold),
  }
}

export type LearnerLessonsReading = {
  readonly placedOutBands: ReadonlyArray<Band>
  readonly keptWordIds: ReadonlySet<WordId>
}

export const gatherLearnerLessons = (
  { cards, retainedLessons, scaffold }: LearnerSnapshot,
  { placedOutBands, keptWordIds }: LearnerLessonsReading,
  lessons: LessonLibrary,
): ReadonlyArray<LearnerLessonView> => {
  const heldCards = heldCardsOf(cards)
  const learner = { cards: heldCards, placedOutBands, scaffold, lessons, keptWordIds }
  return lessons.lessons().map((lesson) => {
    const isPlacedOut = isLessonPlacedOut(lesson, placedOutBands, lessons)
    return {
      lesson,
      isStudied: holdsLessonCards(lesson, cards),
      isRetained: retainedLessons.some(({ lessonId }) => lessonId === lesson.id),
      words: lesson.words.map((word) => wordViewOf(word, isPlacedOut, learner)),
      enteringWordCount: lesson.words.filter(({ id }) => !heldCards.has(id)).length,
    }
  })
}
