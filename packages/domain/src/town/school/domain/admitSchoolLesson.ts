import type { DomainError } from '#DomainError'
import type { HeldCard } from '#learning/domain/HeldCard'
import { holdsLessonCards } from '#learning/domain/holdsLessonCards'
import { cardsInLearningOf } from '#learning/retention/domain/cardsInLearningOf'
import { err, ok, type Result } from '#Result'
import type { TownCatalog } from '../../domain/TownCatalog'
import type { SchoolLesson } from './SchoolLesson'
import type { SchoolLevel } from './SchoolLevel'
import { schoolLevelOf } from './schoolLevelOf'

export type SchoolLessonRefusal = Extract<
  DomainError,
  {
    readonly kind:
      | 'LessonAlreadyStudied'
      | 'LessonSchoolTooLow'
      | 'UnknownTownBuildingLevel'
      | 'LearningCapReached'
  }
>

const admitToLearningCap = (
  lessonWordCount: number,
  cards: ReadonlyArray<HeldCard>,
  school: SchoolLevel,
): Result<SchoolLevel, SchoolLessonRefusal> => {
  const cardsInLearning = cardsInLearningOf(cards)
  if (cardsInLearning + lessonWordCount > school.learningCap) {
    return err({
      kind: 'LearningCapReached',
      learningCap: school.learningCap,
      cardsInLearning,
      lessonWordCount,
    })
  }
  return ok(school)
}

export const admitSchoolLesson = (
  lesson: SchoolLesson,
  enteringWordCount: number,
  cards: ReadonlyArray<HeldCard>,
  schoolLevel: number,
  catalog: TownCatalog,
): Result<SchoolLevel, SchoolLessonRefusal> => {
  if (holdsLessonCards(lesson, cards)) {
    return err({ kind: 'LessonAlreadyStudied', lessonId: lesson.id })
  }
  if (schoolLevel < lesson.requiredSchoolLevel) {
    return err({
      kind: 'LessonSchoolTooLow',
      requiredSchoolLevel: lesson.requiredSchoolLevel,
      schoolLevel,
    })
  }
  const school = schoolLevelOf(schoolLevel, catalog)
  if (!school.ok) {
    return school
  }
  return admitToLearningCap(enteringWordCount, cards, school.value)
}
