import type { ReviewVerdict } from '@mygame/contracts'
import { isoOf } from '#platform/infrastructure/http/isoOf'
import type { ReviewVerdictView } from './gatherReviewVerdict'

export const presentReviewVerdict = (view: ReviewVerdictView): ReviewVerdict => {
  if (view.kind === 'nearMiss') {
    return { kind: 'nearMiss' }
  }
  const shown = {
    word: view.word,
    gloss: view.gloss,
    dueAt: isoOf(view.dueAt),
    stableWordCount: view.stableWordCount,
    retainedWordCount: view.retainedWordCount,
    openedLevel: null,
  }
  if (view.kind === 'wrong') {
    return { ...shown, kind: 'wrong' }
  }
  return {
    ...shown,
    kind: 'correct',
    earnedSkill: null,
    retainedLesson:
      view.retainedLesson === null
        ? null
        : { lessonId: view.retainedLesson.lessonId, words: [...view.retainedLesson.words] },
  }
}
