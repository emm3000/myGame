import type { ReviewVerdict } from '@mygame/contracts'
import { isoOf } from '#platform/infrastructure/http/isoOf'
import type { ReviewVerdictView } from './gatherReviewVerdict'
import { presentSentenceComparison } from './presentSentenceComparison'

export const presentReviewVerdict = (view: ReviewVerdictView): ReviewVerdict => {
  if (view.kind === 'nearMiss') {
    return { kind: 'nearMiss' }
  }
  if (view.kind === 'comparison') {
    return { kind: 'comparison', ...presentSentenceComparison(view.comparison) }
  }
  const shown = {
    word: view.word,
    gloss: view.gloss,
    dueAt: isoOf(view.dueAt),
    stableWordCount: view.stableWordCount,
    retainedWordCount: view.retainedWordCount,
  }
  if (view.kind !== 'correct') {
    return { ...shown, kind: view.kind }
  }
  return {
    ...shown,
    kind: 'correct',
    retainedLesson:
      view.retainedLesson === null
        ? null
        : { lessonId: view.retainedLesson.lessonId, words: [...view.retainedLesson.words] },
    ...(view.frame === null ? {} : { frame: view.frame }),
  }
}
