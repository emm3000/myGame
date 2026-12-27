import type { LessonLibrary } from '#content/domain/LessonLibrary'
import type { DomainError } from '#DomainError'
import type { MemoryTerms } from '#memory/domain/MemoryTerms'
import type { PlayerId } from '#player/PlayerId'
import { ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import type { LessonWord } from '../../domain/Lesson'
import { glossOf } from '../../scaffold/domain/glossOf'
import type { Scaffold } from '../../scaffold/domain/Scaffold'
import type { CallOffer, CallPhrase } from '../domain/CallPhrase'
import type { CallStores } from '../domain/CallStores'
import { callPhrasesOf } from '../domain/callPhrasesOf'
import { callWindowStartAt } from '../domain/callWindowStartAt'
import { refuseSpentCallBudget } from '../domain/refuseSpentCallBudget'
import type { Story } from '../domain/Story'

export type CallTerms = {
  readonly lessons: Pick<LessonLibrary, 'lessons' | 'keptSecondsBeforeDue' | 'callBudget'>
  readonly story: Story
  readonly memoryTerms: MemoryTerms
}

const callPhraseOf = (word: LessonWord, scaffold: Scaffold): CallPhrase => ({
  wordId: word.id,
  phrase: word.acceptedForms[0],
  meaning: glossOf(word, scaffold),
})

export const admitCall = async (
  playerId: PlayerId,
  { learners, calls }: Pick<CallStores, 'learners' | 'calls'>,
  { lessons, story, memoryTerms }: CallTerms,
  readAt: Instant,
): Promise<Result<CallOffer, DomainError>> => {
  const learner = await learners.storedLearnerOf(playerId)
  if (!learner.ok) {
    return learner
  }
  const { cards, scaffold } = learner.value
  const repliedCalls = await calls.repliedCallsBy(playerId)
  const phrases = callPhrasesOf(
    story,
    { lessons: lessons.lessons(), cards, repliedCalls },
    readAt,
    { memory: memoryTerms, keptSecondsBeforeDue: lessons.keptSecondsBeforeDue() },
  )
  if (!phrases.ok) {
    return phrases
  }
  const counted = await calls.repliedCallsAfter(callWindowStartAt(readAt))
  const open = refuseSpentCallBudget(counted, playerId, lessons.callBudget())
  if (!open.ok) {
    return open
  }
  const [first, second, third] = phrases.value
  return ok([
    callPhraseOf(first, scaffold),
    callPhraseOf(second, scaffold),
    callPhraseOf(third, scaffold),
  ])
}
