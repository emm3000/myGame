import { assert, describe, expect, it } from 'vitest'
import { inMemoryAccounts } from '#account/testing/inMemoryAccounts'
import { MemoryCard } from '#memory/domain/MemoryCard'
import type { PlacementScore } from '#placement/domain/Placement'
import type { Clock } from '#platform/domain/Clock'
import { inMemoryUnitOfWork } from '#platform/testing/inMemoryUnitOfWork'
import { err, ok } from '#Result'
import { Instant } from '#time/Instant'
import type { Lesson } from '../../domain/Lesson'
import type { LearnerReader } from '../../overview/domain/LearnerReader'
import { type InMemoryCards, inMemoryCards, type OwnedCard } from '../../testing/inMemoryCards'
import type { Band } from '../domain/Band'
import type { BandStartRepository } from '../domain/BandStartRepository'
import { inMemoryBandStarts } from '../testing/inMemoryBandStarts'
import { inMemoryBands } from '../testing/inMemoryBands'
import { inMemoryLessons } from '../testing/inMemoryLessons'
import { lessonOne } from '../testing/lessonOne'
import { StartLesson } from './StartLesson'

const learner = 'learner-1'

const startAt = Instant.fromEpochMilliseconds(Date.parse('2026-12-11T09:00:00Z'))

const earlierAt = Instant.fromEpochMilliseconds(Date.parse('2026-12-10T09:00:00Z'))

const bandWordLesson = (id: string, headwords: ReadonlyArray<string>): Lesson => ({
  ...lessonOne,
  id,
  words: headwords.map((headword) => ({
    ...lessonOne.words[0],
    id: `word-${headword}`,
    acceptedForms: [headword],
    gloss: headword,
    definition: `definition of ${headword}`,
    frames: [{ frame: headword, gappedFrame: headword }],
  })),
})

const firstBandLesson = bandWordLesson('lesson-17', ['say', 'make', 'know'])

const secondBandLesson = bandWordLesson('lesson-18', ['time', 'year'])

const bandsOf = inMemoryBands([{ band: 1, lessonIds: ['lesson-17', 'lesson-18'], words: [] }])

const passingScoreOf = (band: Band): PlacementScore => ({ band, score: 29, takenAt: earlierAt })

const learnersOver = (
  cards: InMemoryCards,
  bandStarts: BandStartRepository,
  placementScores: ReadonlyArray<PlacementScore>,
): LearnerReader => ({
  storedLearnerOf: async (playerId) => {
    const held = await cards.cardsOf(playerId)
    if (!held.ok) {
      return held
    }
    const starts = await bandStarts.bandStartsOf(playerId)
    if (!starts.ok) {
      return starts
    }
    return ok({
      cards: held.value,
      retainedLessons: [],
      bandStarts: starts.value,
      placementScores,
      scaffold: 'es',
      scaffoldVersion: 1,
    })
  },
})

type Setup = {
  readonly cards?: ReadonlyArray<OwnedCard>
  readonly placedOut?: ReadonlyArray<Band>
}

const learnerOf = ({ cards = [], placedOut = [] }: Setup = {}) => {
  const heldCards = inMemoryCards(cards)
  const bandStarts = inMemoryBandStarts([])
  const learners = learnersOver(heldCards, bandStarts, placedOut.map(passingScoreOf))
  const startOn = (lessonId: string, at: Instant): ReturnType<StartLesson['execute']> => {
    const frozenClock: Clock = { now: () => at }
    return new StartLesson({
      unitOfWork: inMemoryUnitOfWork({
        accounts: inMemoryAccounts(),
        cards: heldCards,
        bandStarts,
        learners,
      }),
      clock: frozenClock,
      lessons: {
        ...inMemoryLessons([lessonOne, firstBandLesson, secondBandLesson], []),
        ...bandsOf,
      },
    }).execute({ playerId: learner, lessonId })
  }
  return {
    heldCards,
    bandStarts,
    start: (lessonId: string) => startOn(lessonId, startAt),
    startOn,
  }
}

const cardHeld = (wordId: string): OwnedCard => ({
  playerId: learner,
  wordId,
  card: MemoryCard.entered(earlierAt),
})

describe('StartLesson', () => {
  it('enters a card for each word the learner holds none of, due at the start', async () => {
    const { heldCards, start } = learnerOf()

    const started = await start('lesson-1')

    assert(started.ok)
    expect(heldCards.enteredWordIdsOf(learner)).toEqual(lessonOne.words.map(({ id }) => id))
    expect(lessonOne.words.map(({ id }) => heldCards.heldCardOf(learner, id)?.card)).toEqual(
      lessonOne.words.map(() => MemoryCard.entered(startAt)),
    )
  })

  it('answers the learner read with the cards it entered', async () => {
    const { start } = learnerOf()

    const started = await start('lesson-1')

    assert(started.ok)
    expect(started.value.at).toEqual(startAt)
    expect(started.value.cards.map(({ wordId }) => wordId).sort()).toEqual(
      lessonOne.words.map(({ id }) => id).sort(),
    )
  })

  it('refuses a lesson the curriculum lacks', async () => {
    const { start } = learnerOf()

    expect(await start('lesson-99')).toEqual(err({ kind: 'LessonNotFound', lessonId: 'lesson-99' }))
  })

  it('refuses a lesson whose every word holds a card', async () => {
    const { heldCards, start } = learnerOf({
      cards: lessonOne.words.map(({ id }) => cardHeld(id)),
    })

    expect(await start('lesson-1')).toEqual(
      err({ kind: 'LessonAlreadyStudied', lessonId: 'lesson-1' }),
    )
    expect(heldCards.heldCardOf(learner, 'home')?.card).toEqual(MemoryCard.entered(earlierAt))
  })

  it('enters the owed word of a started lesson alone', async () => {
    const owedWord = 'food'
    const heldWordIds = lessonOne.words.map(({ id }) => id).filter((id) => id !== owedWord)
    const { heldCards, start } = learnerOf({ cards: heldWordIds.map(cardHeld) })

    const started = await start('lesson-1')

    assert(started.ok)
    expect(heldCards.heldCardOf(learner, owedWord)?.card).toEqual(MemoryCard.entered(startAt))
    expect(heldWordIds.map((id) => heldCards.heldCardOf(learner, id)?.card)).toEqual(
      heldWordIds.map(() => MemoryCard.entered(earlierAt)),
    )
  })

  it('stores the band start at the first lesson of a band', async () => {
    const { bandStarts, start } = learnerOf()

    await start('lesson-17')

    expect(await bandStarts.bandStartsOf(learner)).toEqual(ok([{ band: 1, startedAt: startAt }]))
  })

  it('keeps the band start of the band’s first lesson at its next lesson', async () => {
    const { bandStarts, startOn } = learnerOf()
    await startOn('lesson-17', earlierAt)

    await startOn('lesson-18', startAt)

    expect(await bandStarts.bandStartsOf(learner)).toEqual(ok([{ band: 1, startedAt: earlierAt }]))
  })

  it('stores no band start for a band placed out of', async () => {
    const { bandStarts, start } = learnerOf({ placedOut: [1] })

    await start('lesson-17')

    expect(await bandStarts.bandStartsOf(learner)).toEqual(ok([]))
  })

  it('stores no band start for a lesson outside every band', async () => {
    const { bandStarts, start } = learnerOf()

    await start('lesson-1')

    expect(await bandStarts.bandStartsOf(learner)).toEqual(ok([]))
  })
})
