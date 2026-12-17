import type { LearnerOverview } from '@mygame/contracts'
import type { LearnerNextStep, LearnerSnapshot } from '@mygame/domain'
import { presentScaffold } from '#account/infrastructure/http/presentScaffold'
import { isoOf } from '#platform/infrastructure/http/isoOf'
import type { LearnerLessonView } from './gatherLearnerLessons'
import type { LearnerView } from './gatherLearnerView'

const presentLesson = ({
  lesson,
  isStudied,
  isRetained,
  words,
  enteringWordCount,
}: LearnerLessonView): LearnerOverview['lessons'][number] => ({
  id: lesson.id,
  theme: lesson.theme,
  topic: lesson.topic,
  isStudied,
  isRetained,
  words: words.map(({ wordId, word, standing, reading, support }) => ({
    wordId,
    word,
    standing,
    reading: reading === null ? null : { word: reading.word, frame: [...reading.frame] },
    support: { ...support },
  })),
  enteringWordCount,
})

const presentNextStep = (step: LearnerNextStep): LearnerOverview['nextStep'] =>
  step.kind === 'reviews' ? { ...step, readFirst: [...step.readFirst] } : step

export const presentLearnerOverview = (
  snapshot: LearnerSnapshot,
  view: LearnerView,
): LearnerOverview => ({
  lessons: view.lessons.map((lesson) => presentLesson(lesson)),
  texts: view.texts.map(({ id, title, fromLessonId }) => ({ id, title, fromLessonId })),
  bandLines: view.bandLines.map(({ band, count, total }) => ({ band, count, total })),
  learning: { retainedWords: view.retainedWords },
  stableWordCount: view.stableWordCount,
  retainedWordCount: view.retainedWordCount,
  nextStep: presentNextStep(view.nextStep),
  chromePhase: view.chromePhase,
  ...presentScaffold(snapshot),
  nextDueAt: view.nextDueAt === null ? null : isoOf(view.nextDueAt),
  readAt: isoOf(snapshot.at),
})
