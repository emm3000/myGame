import type { DueReview, Reviews } from '@mygame/contracts'
import type { DueReviews, PromptedReview } from '@mygame/domain'
import { isoOf } from '#platform/infrastructure/http/isoOf'
import { presentSentenceComparison } from './presentSentenceComparison'

const presentDueReview = ({ wordId, lessonId, dueAt, prompt }: PromptedReview): DueReview => {
  const asked = { wordId, lessonId, dueAt: isoOf(dueAt) }
  switch (prompt.mode) {
    case 'recognition':
      return { ...asked, ...prompt, frame: [...prompt.frame], choices: [...prompt.choices] }
    case 'recall':
      return { ...asked, ...prompt, gappedFrame: [...prompt.gappedFrame] }
    case 'sentence':
      return {
        ...asked,
        ...prompt,
        gappedFrame: [...prompt.gappedFrame],
        comparison:
          prompt.comparison === null ? null : presentSentenceComparison(prompt.comparison),
      }
  }
}

export const presentReviews = ({ due, readFirst, nextDueAt, readAt }: DueReviews): Reviews => ({
  due: due.map(presentDueReview),
  readFirst: [...readFirst],
  nextDueAt: nextDueAt === null ? null : isoOf(nextDueAt),
  readAt: isoOf(readAt),
})
