import type { DomainError } from '#DomainError'
import { MemoryCard } from '#memory/domain/MemoryCard'
import { placedOutBandsOf } from '#placement/domain/placedOutBandsOf'
import type { Clock } from '#platform/domain/Clock'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import type { PlayerId } from '#player/PlayerId'
import { err, ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import { mutateLearner } from '../../application/mutateLearner'
import type { Lesson, LessonId, LessonWord } from '../../domain/Lesson'
import { takeLearnerSnapshot } from '../../overview/application/takeLearnerSnapshot'
import type { StoredLearner } from '../../overview/domain/LearnerReader'
import type { LearnerSnapshot } from '../../overview/domain/LearnerSnapshot'
import type { BandCatalog } from '../domain/BandCatalog'
import { isLessonPlacedOut } from '../domain/isLessonPlacedOut'
import type { LessonCatalog } from '../domain/LessonCatalog'
import type { LessonStartStores } from '../domain/LessonStartStores'
import { wordsWithoutCardOf } from '../domain/wordsWithoutCardOf'

export type StartLessonCommand = {
  readonly playerId: PlayerId
  readonly lessonId: LessonId
}

type StartLessonCatalog = Pick<LessonCatalog, 'lessonOf'> & Pick<BandCatalog, 'bandOfLesson'>

export type StartLessonDependencies = {
  readonly unitOfWork: UnitOfWork<LessonStartStores>
  readonly clock: Clock
  readonly lessons: StartLessonCatalog
}

type AdmittedLesson = {
  readonly lesson: Lesson
  readonly entering: ReadonlyArray<LessonWord>
}

const admitLesson = (
  lessonId: LessonId,
  learner: StoredLearner,
  lessons: StartLessonCatalog,
): Result<AdmittedLesson, DomainError> => {
  const lesson = lessons.lessonOf(lessonId)
  if (lesson === undefined) {
    return err({ kind: 'LessonNotFound', lessonId })
  }
  const entering = wordsWithoutCardOf(lesson, learner.cards)
  if (entering.length === 0) {
    return err({ kind: 'LessonAlreadyStudied', lessonId })
  }
  return ok({ lesson, entering })
}

const saveEnteredCards = async (
  playerId: PlayerId,
  entering: ReadonlyArray<LessonWord>,
  { cards }: LessonStartStores,
  now: Instant,
): Promise<Result<void, DomainError>> => {
  for (const { id } of entering) {
    const saved = await cards.save(playerId, { wordId: id, card: MemoryCard.entered(now) })
    if (!saved.ok) {
      return saved
    }
  }
  return ok(undefined)
}

const saveBandStart = (
  playerId: PlayerId,
  lesson: Lesson,
  learner: StoredLearner,
  { startedBands }: LessonStartStores,
  { lessons, now }: { readonly lessons: StartLessonCatalog; readonly now: Instant },
): Promise<Result<void, DomainError>> => {
  const band = lessons.bandOfLesson(lesson.id)
  const isStarted = learner.bandStarts.some((start) => start.band === band)
  const isPlacedOut = isLessonPlacedOut(lesson, placedOutBandsOf(learner.placementScores), lessons)
  if (band === undefined || isStarted || isPlacedOut) {
    return Promise.resolve(ok(undefined))
  }
  return startedBands.save(playerId, { band, startedAt: now })
}

const startLessonIn = async (
  { playerId, lessonId }: StartLessonCommand,
  stores: LessonStartStores,
  lessons: StartLessonCatalog,
  now: Instant,
): Promise<Result<void, DomainError>> => {
  const learner = await stores.learners.storedLearnerOf(playerId)
  if (!learner.ok) {
    return learner
  }
  const admitted = admitLesson(lessonId, learner.value, lessons)
  if (!admitted.ok) {
    return admitted
  }
  const { lesson, entering } = admitted.value
  const entered = await saveEnteredCards(playerId, entering, stores, now)
  if (!entered.ok) {
    return entered
  }
  return saveBandStart(playerId, lesson, learner.value, stores, { lessons, now })
}

export class StartLesson {
  constructor(private readonly dependencies: StartLessonDependencies) {}

  async execute(command: StartLessonCommand): Promise<Result<LearnerSnapshot, DomainError>> {
    const { unitOfWork, clock, lessons } = this.dependencies
    return mutateLearner(
      command.playerId,
      async (stores) => {
        const now = clock.now()
        const started = await startLessonIn(command, stores, lessons, now)
        return started.ok ? takeLearnerSnapshot(command.playerId, stores.learners, now) : started
      },
      unitOfWork,
    )
  }
}
