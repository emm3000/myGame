import {
  defaultMemoryTerms,
  dueInstantOf,
  type HeldCard,
  Instant,
  type LearnerWordsReader,
  MemoryCard,
  type MemoryRating,
  type PlayerId,
  type ReviewLogEntry,
  reviewFormatOf,
  reviewMemoryCard,
  type StoredLearnerWords,
  type WordId,
} from '@mygame/domain'
import { assert, describe, expect, it } from 'vitest'

export type ReviewedWord = HeldCard & {
  readonly entries: ReadonlyArray<ReviewLogEntry>
}

export type ReviewedPlayer = Pick<StoredLearnerWords, 'scaffold'> & {
  readonly playerId: PlayerId
  readonly words: ReadonlyArray<ReviewedWord>
}

const ana = '00000000-0000-4000-8000-000000000001'
const bruno = '00000000-0000-4000-8000-000000000002'
const nobody = '00000000-0000-4000-8000-000000000003'

const LAST_REVIEWS = 6

const MILLISECONDS_PER_DAY = 86_400_000

const instantOf = (iso: string): Instant => Instant.fromEpochMilliseconds(Date.parse(iso))

const enteredAt = instantOf('2026-12-16T09:00:00Z')

const reviewedAtEachDue = (
  playerId: PlayerId,
  wordId: WordId,
  ratings: ReadonlyArray<MemoryRating>,
): ReviewedWord =>
  ratings.reduce<ReviewedWord>(
    ({ card, entries }, rating) => {
      const reviewedAt = dueInstantOf(card, defaultMemoryTerms)
      assert(reviewedAt.ok)
      const after = reviewMemoryCard(card, rating, reviewedAt.value, defaultMemoryTerms)
      assert(after.ok)
      const { lastReviewAt } = card.stored
      const entry: ReviewLogEntry = {
        playerId,
        wordId,
        reviewedAt: reviewedAt.value,
        format: reviewFormatOf(card),
        answer: rating === 'again' ? 'home' : wordId,
        nearMissAnswer: null,
        hintShown: false,
        rating,
        elapsedDays:
          lastReviewAt === null
            ? null
            : Math.floor(
                (reviewedAt.value.epochMilliseconds - lastReviewAt.epochMilliseconds) /
                  MILLISECONDS_PER_DAY,
              ),
        shownFrame: null,
        sentenceGrade: null,
        before: card.stored,
        after: after.value.stored,
      }
      return { wordId, card: after.value, entries: [...entries, entry] }
    },
    { wordId, card: MemoryCard.entered(enteredAt), entries: [] },
  )

export const learnerWordsReaderContract = (
  adapter: string,
  arrange: (players: ReadonlyArray<ReviewedPlayer>) => Promise<LearnerWordsReader>,
): void => {
  const wordsOf = async (
    players: ReadonlyArray<ReviewedPlayer>,
    playerId: PlayerId,
  ): Promise<StoredLearnerWords> => {
    const read = await (await arrange(players)).storedWordsOf(playerId, LAST_REVIEWS)
    assert(read.ok)
    return read.value
  }

  describe(`${adapter} as a LearnerWordsReader`, () => {
    it('reads the scaffold and each card with its reviews, the latest first', async () => {
      const school = reviewedAtEachDue(ana, 'school', ['good', 'good', 'again'])
      const home = reviewedAtEachDue(ana, 'home', ['good'])

      const stored = await wordsOf(
        [{ playerId: ana, scaffold: 'none', words: [school, home] }],
        ana,
      )

      expect(stored).toEqual({
        scaffold: 'none',
        cards: [
          {
            wordId: 'home',
            card: home.card,
            latestReviews: [{ rating: 'good', reviewedAt: enteredAt }],
          },
          {
            wordId: 'school',
            card: school.card,
            latestReviews: [
              { rating: 'again', reviewedAt: instantOf('2026-12-18T09:10:00Z') },
              { rating: 'good', reviewedAt: instantOf('2026-12-16T09:10:00Z') },
              { rating: 'good', reviewedAt: enteredAt },
            ],
          },
        ],
      })
    })

    it('reads a card never reviewed with no review', async () => {
      const school = reviewedAtEachDue(ana, 'school', [])

      const { cards } = await wordsOf([{ playerId: ana, scaffold: 'es', words: [school] }], ana)

      expect(cards).toEqual([{ wordId: 'school', card: school.card, latestReviews: [] }])
    })

    it('reads the last six reviews of each word, however many the others have', async () => {
      const school = reviewedAtEachDue(ana, 'school', [
        ...(['again', 'good', 'good', 'good'] as const),
        ...(['good', 'again', 'good', 'good'] as const),
      ])
      const work = reviewedAtEachDue(ana, 'work', ['good', 'again'])

      const { cards } = await wordsOf(
        [{ playerId: ana, scaffold: 'es', words: [school, work] }],
        ana,
      )

      expect(
        cards.map(({ latestReviews }) => latestReviews.map(({ rating }) => rating).join(' ')),
      ).toEqual(['good good again good good good', 'again good'])
    })

    it("keeps one player's cards and reviews from another's read", async () => {
      const anasSchool = reviewedAtEachDue(ana, 'school', ['good', 'again', 'again'])
      const brunosSchool = reviewedAtEachDue(bruno, 'school', ['good'])

      const { cards } = await wordsOf(
        [
          { playerId: ana, scaffold: 'es', words: [anasSchool] },
          { playerId: bruno, scaffold: 'es', words: [brunosSchool] },
        ],
        bruno,
      )

      expect(cards).toEqual([
        {
          wordId: 'school',
          card: brunosSchool.card,
          latestReviews: [{ rating: 'good', reviewedAt: enteredAt }],
        },
      ])
    })

    it('refuses a player with no account as AccountNotFound', async () => {
      const reader = await arrange([])

      expect(await reader.storedWordsOf(nobody, LAST_REVIEWS)).toEqual({
        ok: false,
        error: { kind: 'AccountNotFound', playerId: nobody },
      })
    })
  })
}
