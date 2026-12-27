import { inMemoryAccounts } from '#account/testing/inMemoryAccounts'
import type { ShelvedLesson } from '#content/domain/LessonLibrary'
import { MemoryCard } from '#memory/domain/MemoryCard'
import { defaultMemoryTerms } from '#memory/domain/MemoryTerms'
import { inMemoryUnitOfWork } from '#platform/testing/inMemoryUnitOfWork'
import { sequentialIds } from '#platform/testing/sequentialIds'
import { err, ok } from '#Result'
import { Instant } from '#time/Instant'
import type { HeldCard } from '../../domain/HeldCard'
import type { WordId } from '../../domain/Lesson'
import type { LearnerReader } from '../../overview/domain/LearnerReader'
import type { Scaffold } from '../../scaffold/domain/Scaffold'
import type { AnswerCallDependencies } from '../application/AnswerCall'
import type { ReadCallOfferDependencies } from '../application/ReadCallOffer'
import type { ReplyToCallerDependencies } from '../application/ReplyToCaller'
import type { Story } from '../domain/Story'
import { MemoryCalls } from './MemoryCalls'
import { ScriptedCallerLines } from './ScriptedCallerLines'

export const learner = 'ana'

const openedAt = Instant.fromEpochMilliseconds(Date.parse('2026-12-20T10:00:00Z'))

export const hoursAfterOpening = (hours: number): Instant =>
  Instant.fromEpochMilliseconds(openedAt.epochMilliseconds + hours * 3_600_000)

const lemmas = ['find out', 'come up', 'work out', 'run out']

const story: Story = {
  id: 'the-demo-moved',
  firstLine: 'What happened?',
  units: lemmas.map((lemma) => ({ wordId: lemma, forms: [lemma], allowsWordsBetween: false })),
}

const lesson: ShelvedLesson = {
  id: 'lesson-1',
  theme: 'Work',
  topic: 'work',
  words: lemmas.map((lemma) => ({
    id: lemma,
    acceptedForms: [lemma],
    gloss: `es-${lemma}`,
    definition: `the meaning of ${lemma}`,
    frames: [{ frame: `We ${lemma}.`, gappedFrame: 'We ____.' }],
  })),
}

const cardOf = (wordId: WordId, stability: number): ReadonlyArray<HeldCard> => {
  const card = MemoryCard.restore({
    state: 'review',
    step: null,
    stability,
    difficulty: 5,
    lastReviewAt: openedAt,
    lastRating: 'good',
    enteredAt: openedAt,
    retainedAt: null,
  })
  return card.ok ? [{ wordId, card: card.value }] : []
}

export type CallSetup = {
  readonly scaffold?: Scaffold
  readonly heldCount?: number
  readonly firstDueInDays?: number
}

export type CallWorld = AnswerCallDependencies &
  ReadCallOfferDependencies &
  ReplyToCallerDependencies & {
    readonly calls: MemoryCalls
    readonly callerLines: ScriptedCallerLines
    readonly failures: ReadonlyArray<string>
    readonly letHoursPass: (hours: number) => void
    readonly recordCall: (id: string, repliedHoursAfterOpening: number | undefined) => Promise<void>
  }

export const callWorld = ({
  scaffold = 'es',
  heldCount = lemmas.length,
  firstDueInDays = 5,
}: CallSetup = {}): CallWorld => {
  const calls = new MemoryCalls()
  const failures: Array<string> = []
  let now = openedAt
  const cards = lemmas
    .slice(0, heldCount)
    .flatMap((lemma, index) => cardOf(lemma, index === 0 ? firstDueInDays : 5))
  const learners: LearnerReader = {
    storedLearnerOf: async (playerId) =>
      playerId === learner
        ? ok({
            scaffold,
            scaffoldVersion: 0,
            cards,
            retainedLessons: [],
            bandStarts: [],
            placementScores: [],
          })
        : err({ kind: 'AccountNotFound', playerId }),
  }
  return {
    story,
    lessons: {
      lessons: () => [lesson],
      keptSecondsBeforeDue: () => 28_800,
      callBudget: () => ({ callsPerPlayer: 1, callsPerGame: 6 }),
    },
    memoryTerms: defaultMemoryTerms,
    clock: { now: () => now },
    ids: sequentialIds('call'),
    learners,
    calls,
    callerLines: new ScriptedCallerLines(),
    failures,
    failureSink: { write: (line) => failures.push(line) },
    unitOfWork: inMemoryUnitOfWork({ accounts: inMemoryAccounts(), learners, calls }),
    letHoursPass: (hours) => {
      now = Instant.fromEpochMilliseconds(now.epochMilliseconds + hours * 3_600_000)
    },
    recordCall: (id, repliedHoursAfterOpening) =>
      calls.recordAnswered({
        id,
        playerId: learner,
        storyId: story.id,
        phraseWordIds: ['find out', 'come up', 'work out'],
        saidWordIds: [],
        answeredAt: openedAt,
        firstReplyAt:
          repliedHoursAfterOpening === undefined
            ? undefined
            : hoursAfterOpening(repliedHoursAfterOpening),
        finishedAt: undefined,
        replyCount: repliedHoursAfterOpening === undefined ? 0 : 1,
        requestCount: repliedHoursAfterOpening === undefined ? 0 : 1,
        usage: undefined,
        lastFailure: undefined,
      }),
  }
}
