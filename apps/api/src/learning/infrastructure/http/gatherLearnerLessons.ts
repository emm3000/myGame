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
  type SupportLevel,
  type SupportText,
  supportLevelOf,
  supportTextOf,
  type WordId,
  type WordStanding,
  wordStandingOf,
} from '@mygame/domain'

export type LearnerLessonWordView = {
  readonly wordId: WordId
  readonly standing: WordStanding
  readonly reading: { readonly word: string; readonly frame: KeepGoingSpans } | null
  readonly support: Pick<SupportLevel, 'shown'> & SupportText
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

const wordViewOf = (
  word: LessonWord,
  held: HeldCard | undefined,
  isPlacedOut: boolean,
  learner: FrameLearner,
): LearnerLessonWordView => {
  const support = supportLevelOf(held, isPlacedOut, learner.scaffold)
  return {
    wordId: word.id,
    standing: wordStandingOf(held),
    reading: isReadable(held)
      ? { word: word.acceptedForms[0], frame: readingFrameOf(word, learner) }
      : null,
    support: { shown: support.shown, ...supportTextOf(word, support) },
  }
}

export const gatherLearnerLessons = (
  { cards, retainedLessons, scaffold }: LearnerSnapshot,
  placedOutBands: ReadonlyArray<Band>,
  lessons: LessonLibrary,
): ReadonlyArray<LearnerLessonView> => {
  const heldCards = heldCardsOf(cards)
  const frameLearner = { cards: heldCards, placedOutBands, scaffold, lessons }
  return lessons.lessons().map((lesson) => {
    const isPlacedOut = isLessonPlacedOut(lesson, placedOutBands, lessons)
    return {
      lesson,
      isStudied: holdsLessonCards(lesson, cards),
      isRetained: retainedLessons.some(({ lessonId }) => lessonId === lesson.id),
      words: lesson.words.map((word) =>
        wordViewOf(word, heldCards.get(word.id), isPlacedOut, frameLearner),
      ),
      enteringWordCount: lesson.words.filter(({ id }) => !heldCards.has(id)).length,
    }
  })
}
