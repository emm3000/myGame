import { en, es } from '@mygame/catalog'
import type { DueReview, ReviewAnswer, Reviews } from '@mygame/contracts'
import { act, fireEvent, render, screen, within } from '@testing-library/react'
import type { ReactElement } from 'react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient, ApiOutcome } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'
import type { CopyLanguage } from '../copy/playerCopyOf'
import { capitalize } from '../design-system/capitalize'
import { CheckIcon } from '../design-system/icons/CheckIcon'
import { CrossIcon } from '../design-system/icons/CrossIcon'
import {
  answeringOnDemand,
  holdSeconds,
  neverAnswering,
  refusedRead,
  revealSeconds,
  skeletonBlocks,
} from '../design-system/loadingSkeleton.testSupport'
import { townResourceNameOf } from '../resources/townResourceNameOf'
import { shownLinesDrawnAlone } from '../town/lineDrawnAlone.testSupport'

const readInstant = '2026-09-22T12:00:00.000Z'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(readInstant) })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const reviewPath = '/reviews'

const homeRecognition: DueReview = {
  wordId: 'lesson-1-1',
  lessonId: 'lesson-1',
  dueAt: '2026-09-22T11:58:00.000Z',
  mode: 'recognition',
  word: 'home',
  frame: [
    { text: 'We have a new home in this ', support: null },
    { text: 'town', support: { shown: 'beside', text: 'pueblo', language: 'es' } },
    { text: '.', support: null },
  ],
  choices: [
    { choiceId: 'choice-a', gloss: 'escuela' },
    { choiceId: 'choice-b', gloss: 'hogar' },
    { choiceId: 'choice-c', gloss: 'dinero' },
  ],
}

const schoolRecall: DueReview = {
  wordId: 'lesson-1-2',
  lessonId: 'lesson-1',
  dueAt: '2026-09-22T11:59:00.000Z',
  mode: 'recall',
  gloss: 'escuela',
  gappedFrame: [{ text: 'I walk to ____ every day.', support: null }],
}

const withReviews = (
  due: ReadonlyArray<DueReview>,
  nextDueAt: string | null,
  readAt = readInstant,
): Reviews => ({
  due: [...due],
  readFirst: [],
  nextDueAt,
  readAt,
})

const recallDue = withReviews([schoolRecall], null)
const homeDue = withReviews([homeRecognition], null)
const nothingDue = withReviews([], '2026-09-22T12:09:00.000Z')
const noCards = withReviews([], null)

const readingReviews = (...answers: ReadonlyArray<Reviews>) => {
  const reviews = vi.fn<ApiClient['reviews']>()
  for (const answer of answers) {
    reviews.mockResolvedValueOnce({ ok: true, value: answer })
  }
  const last = answers.at(-1) ?? noCards
  return reviews.mockResolvedValue({ ok: true, value: last })
}

const showReview = async (
  shown: Reviews | ApiClient['reviews'],
  overrides: Partial<ApiClient> = {},
): Promise<void> => {
  renderAppAt(
    reviewPath,
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      reviews: typeof shown === 'function' ? shown : readingReviews(shown),
      ...overrides,
    }),
  )
  await passSeconds(0)
}

const answering = (verdict: ReviewAnswer['verdict']) =>
  vi.fn(async () => ({ ok: true as const, value: { verdict } }))

const reviewRegion = (): HTMLElement => screen.getByRole('region', { name: es.reviewTitle() })

const answerField = (): HTMLElement => screen.getByLabelText(es.reviewAnswerField())

const typeAndCheck = async (answer: string): Promise<void> => {
  fireEvent.change(answerField(), { target: { value: answer } })
  fireEvent.click(screen.getByRole('button', { name: es.reviewCheck() }))
  await passSeconds(0)
}

it('reads the review while the reviews are on their way', async () => {
  await showReview(() => new Promise<ApiOutcome<Reviews>>(() => undefined))

  expect(screen.getByText(es.reviewLoading())).toBeTruthy()
})

it('offers to read the reviews again after a failed read', async () => {
  const reviews = vi
    .fn<ApiClient['reviews']>()
    .mockResolvedValueOnce({ ok: false, refusal: 'Unexpected' })
    .mockResolvedValue({ ok: true, value: recallDue })
  await showReview(reviews)

  expect(screen.getByText(es.reviewFailed())).toBeTruthy()
  fireEvent.click(screen.getByRole('button', { name: es.reviewRetry() }))
  await passSeconds(0)

  expect(screen.getByText('escuela')).toBeTruthy()
})

it("reads the due reviews from the player's reviews", async () => {
  await showReview(recallDue)

  expect(screen.getByText('escuela')).toBeTruthy()
  expect(screen.getByText(es.reviewDueCount({ count: 1 }))).toBeTruthy()
})

it('groups the thousands of the reviews due', async () => {
  const manyDue = Array.from({ length: 1200 }, (_, index) => ({
    ...schoolRecall,
    wordId: `word-${index}`,
  }))
  await showReview(withReviews(manyDue, null))

  expect(screen.getByText('Por repasar: 1 200')).toBeTruthy()
})

it('tells a player with no cards there is nothing to review yet', async () => {
  await showReview(noCards)

  expect(screen.getByText(es.reviewNoCards())).toBeTruthy()
})

it('offers no practice when nothing is due and names the next review', async () => {
  await showReview(nothingDue)

  expect(screen.getByText(es.reviewNothingDue())).toBeTruthy()
  expect(screen.getByText('9 min')).toBeTruthy()
  expect(within(reviewRegion()).queryByRole('button')).toBeNull()
})

const readFiveMinutesAhead = withReviews([], '2026-09-22T12:09:00.000Z', '2026-09-22T12:05:00.000Z')

it('names the next review from the instant the server read the reviews at', async () => {
  await showReview(readFiveMinutesAhead)

  expect(screen.getByText('4 min')).toBeTruthy()
})

it("paces the next review on the server's read instant", async () => {
  const reviews = readingReviews(readFiveMinutesAhead, recallDue)
  await showReview(reviews)

  await passSeconds(4 * 60)

  expect(screen.getByText('escuela')).toBeTruthy()
})

it('draws only the cards the api answers as due, the first one first', async () => {
  await showReview(withReviews([homeRecognition, schoolRecall], null))

  expect(screen.getByText(es.reviewDueCount({ count: 2 }))).toBeTruthy()
  expect(screen.getByRole('heading', { name: 'home' })).toBeTruthy()
  expect(screen.queryByText('I walk to ____ every day.')).toBeNull()
})

it('marks the English item and its es glosses with their languages', async () => {
  await showReview(withReviews([homeRecognition], null))

  expect(screen.getByRole('heading', { name: 'home' }).getAttribute('lang')).toBe('en')
  expect(screen.getByText('We have a new home in this town.').getAttribute('lang')).toBe('en')
  expect(screen.getByText('hogar').getAttribute('lang')).toBe('es')
})

it('sends the chosen meaning by its choice id', async () => {
  const answerReview = answering({
    kind: 'correct',
    word: 'home',
    gloss: 'hogar',
    dueAt: readInstant,
    stableWordCount: 0,
    retainedWordCount: 0,
    openedLevel: null,
    retainedLesson: null,
    earnedSkill: null,
  })
  await showReview(withReviews([homeRecognition], null), { answerReview })

  fireEvent.click(screen.getByRole('radio', { name: 'hogar' }))
  fireEvent.click(screen.getByRole('button', { name: es.reviewCheck() }))
  await passSeconds(0)

  expect(answerReview).toHaveBeenCalledWith({ wordId: 'lesson-1-1', answer: 'choice-b' })
})

it('asks the gloss of a recall card in a labelled English field', async () => {
  await showReview(recallDue)

  expect(screen.getByText('escuela').getAttribute('lang')).toBe('es')
  expect(screen.getByText('I walk to ____ every day.').getAttribute('lang')).toBe('en')
  expect(answerField().getAttribute('lang')).toBe('en')
})

it('sends the answer exactly as typed, spaces and case kept', async () => {
  const answerReview = answering({ kind: 'nearMiss' })
  await showReview(recallDue, { answerReview })

  await typeAndCheck(' Scool ')

  expect(answerReview).toHaveBeenCalledWith({ wordId: 'lesson-1-2', answer: ' Scool ' })
})

it('reads the check as under way while the answer is on its way', async () => {
  const answerReview = vi.fn(() => new Promise<ApiOutcome<ReviewAnswer>>(() => undefined))
  await showReview(recallDue, { answerReview })

  await typeAndCheck('school')

  const check = screen.getByRole('button', {
    name: es.reviewCheck(),
    description: es.reviewChecking(),
  })
  expect(check.getAttribute('aria-busy')).toBe('true')
})

it('keeps the typed field after a near-miss', async () => {
  await showReview(recallDue, { answerReview: answering({ kind: 'nearMiss' }) })

  await typeAndCheck('scool')

  expect(screen.getByText(es.reviewNearMiss())).toBeTruthy()
  expect(screen.getByDisplayValue('scool')).toBe(answerField())
  expect(screen.getByRole('button', { name: es.reviewCheck() })).toBeTruthy()
})

it('shows one hint line per word the api answers', async () => {
  const hintRequest = vi.fn(async () => ({
    ok: true as const,
    value: {
      words: [
        { firstLetter: 'g', letterCount: 4 },
        { firstLetter: 'u', letterCount: 2 },
      ],
    },
  }))
  await showReview(recallDue, { reviewHint: hintRequest })

  fireEvent.click(screen.getByRole('button', { name: es.reviewAskHint() }))
  await passSeconds(0)

  expect(hintRequest).toHaveBeenCalledWith('lesson-1-2')
  expect(screen.getByText(es.reviewHint({ firstLetter: 'g', letterCount: 4 }))).toBeTruthy()
  expect(screen.getByText(es.reviewHint({ firstLetter: 'u', letterCount: 2 }))).toBeTruthy()
})

it('shows the correct form beside the answer after a wrong answer', async () => {
  const answerReview = answering({
    kind: 'wrong',
    word: 'school',
    gloss: 'escuela',
    dueAt: readInstant,
    stableWordCount: 0,
    retainedWordCount: 0,
    openedLevel: null,
  })
  await showReview(recallDue, { answerReview })

  await typeAndCheck('house')

  expect(screen.getByText(es.reviewWrong())).toBeTruthy()
  expect(screen.getByText('house').getAttribute('lang')).toBe('en')
  expect(screen.getByText('school').getAttribute('lang')).toBe('en')
  expect(screen.getByText(es.reviewComesBack())).toBeTruthy()
})

it('shows the gloss chosen beside the right one after a wrong recognition', async () => {
  const answerReview = answering({
    kind: 'wrong',
    word: 'home',
    gloss: 'hogar',
    dueAt: readInstant,
    stableWordCount: 0,
    retainedWordCount: 0,
    openedLevel: null,
  })
  await showReview(withReviews([homeRecognition], null), { answerReview })

  fireEvent.click(screen.getByRole('radio', { name: 'dinero' }))
  fireEvent.click(screen.getByRole('button', { name: es.reviewCheck() }))
  await passSeconds(0)

  const verdict = screen.getByRole('region', { name: es.reviewWrong() })
  expect(within(verdict).getByText('dinero').getAttribute('lang')).toBe('es')
  expect(within(verdict).getByText('hogar').getAttribute('lang')).toBe('es')
})

const correctSchool: ReviewAnswer['verdict'] = {
  kind: 'correct',
  word: 'school',
  gloss: 'escuela',
  dueAt: readInstant,
  stableWordCount: 0,
  retainedWordCount: 0,
  openedLevel: null,
  retainedLesson: null,
  earnedSkill: null,
}

it('re-reads the reviews after an answer', async () => {
  const reviews = readingReviews(recallDue, nothingDue)
  await showReview(reviews, { answerReview: answering(correctSchool) })

  await typeAndCheck('school')

  expect(reviews).toHaveBeenCalledTimes(2)
})

it('moves to the next due card after a correct answer', async () => {
  const reviews = readingReviews(
    withReviews([schoolRecall, homeRecognition], null),
    withReviews([homeRecognition], null),
  )
  await showReview(reviews, { answerReview: answering(correctSchool) })

  await typeAndCheck('school')
  expect(screen.getByText(es.reviewCorrect())).toBeTruthy()
  fireEvent.click(screen.getByRole('button', { name: es.reviewNext() }))
  await passSeconds(0)

  expect(screen.getByRole('heading', { name: 'home' })).toBeTruthy()
})

const foodSkill = {
  lessonId: 'lesson-1',
  resource: 'food' as const,
  ratePercent: 5,
  earnedAt: readInstant,
  words: ['home', 'school'],
}

it('names the skill a correct answer earns at the level the api answers', async () => {
  const answerReview = answering({
    ...correctSchool,
    retainedLesson: null,
    earnedSkill: { ...foodSkill, level: 2, ratePerHourBefore: 120, ratePerHourAfter: 126 },
  })
  await showReview(recallDue, { answerReview })

  await typeAndCheck('school')

  expect(
    screen.getByText(es.reviewSkillEarned({ resource: townResourceNameOf(es, 'food'), level: 2 })),
  ).toBeTruthy()
  expect(
    screen.getByText(es.reviewSkillRate({ percent: 5, resource: townResourceNameOf(es, 'food') })),
  ).toBeTruthy()
})

it('shows an earned skill without rates while the player holds no town', async () => {
  const answerReview = answering({
    ...correctSchool,
    retainedLesson: null,
    earnedSkill: { ...foodSkill, level: 1, ratePerHourBefore: null, ratePerHourAfter: null },
  })
  await showReview(recallDue, { answerReview })

  await typeAndCheck('school')

  expect(
    screen.getByText(es.reviewSkillEarned({ resource: townResourceNameOf(es, 'food'), level: 1 })),
  ).toBeTruthy()
  expect(
    screen.getByText(es.reviewSkillRate({ percent: 5, resource: townResourceNameOf(es, 'food') })),
  ).toBeTruthy()
})

it('draws the opened level after the verdict line and the earned skill', async () => {
  const answerReview = answering({
    ...correctSchool,
    openedLevel: 3,
    retainedLesson: null,
    earnedSkill: { ...foodSkill, level: 2, ratePerHourBefore: 120, ratePerHourAfter: 126 },
  })
  await showReview(recallDue, { answerReview })

  await typeAndCheck('school')

  const verdict = screen.getByRole('region', { name: es.reviewCorrect() })
  const lines = Array.from(verdict.querySelectorAll('p'), (line) => line.textContent)
  const levelLine = es.reviewLevelOpen({ level: 3 })
  expect(lines.at(-1)).toBe(levelLine)
  expect(lines.indexOf(es.reviewCorrect())).toBeLessThan(lines.indexOf(levelLine))
  expect(
    lines.indexOf(es.reviewSkillEarned({ resource: townResourceNameOf(es, 'food'), level: 2 })),
  ).toBeLessThan(lines.indexOf(levelLine))
})

it('draws no level line when a correct answer opens none', async () => {
  await showReview(recallDue, { answerReview: answering(correctSchool) })

  await typeAndCheck('school')

  const verdict = screen.getByRole('region', { name: es.reviewCorrect() })
  const lines = Array.from(verdict.querySelectorAll('p'), (line) => line.textContent)
  expect(lines.at(-1)).toBe(es.reviewCorrect())
})

it('draws no level line after a wrong answer', async () => {
  const answerReview = answering({
    kind: 'wrong',
    word: 'school',
    gloss: 'escuela',
    dueAt: readInstant,
    stableWordCount: 0,
    retainedWordCount: 0,
    openedLevel: 3,
  })
  await showReview(recallDue, { answerReview })

  await typeAndCheck('house')

  expect(screen.getByText(es.reviewWrong())).toBeTruthy()
  expect(screen.queryByText(es.reviewLevelOpen({ level: 3 }))).toBeNull()
})

it('caps the typed answer at the 100 characters the api accepts', async () => {
  await showReview(recallDue)

  expect(answerField().getAttribute('maxLength')).toBe('100')
})

it('blocks the check of a recall card while the field is empty', async () => {
  const answerReview = answering({ kind: 'nearMiss' })
  await showReview(recallDue, { answerReview })

  const check = screen.getByRole('button', { name: es.reviewCheck() })
  fireEvent.click(check)
  await passSeconds(0)

  expect(check.getAttribute('aria-disabled')).toBe('true')
  expect(answerReview).not.toHaveBeenCalled()
})

it('says in view that the check of a recall card waits for an answer', async () => {
  await showReview(recallDue)

  expect(
    screen.getByRole('button', { name: es.reviewCheck(), description: es.reviewCheckEmpty() }),
  ).toBeTruthy()
})

it('says in view that the check of a recognition card waits for a choice', async () => {
  await showReview(homeDue)

  expect(
    screen.getByRole('button', { name: es.reviewCheck(), description: es.reviewCheckNoChoice() }),
  ).toBeTruthy()
})

it('sends nothing when enter is pressed in the empty recall field', async () => {
  const answerReview = answering({ kind: 'nearMiss' })
  await showReview(recallDue, { answerReview })

  const field = answerField()
  fireEvent.keyDown(field, { key: 'Enter' })
  fireEvent.submit(field)
  await passSeconds(0)

  expect(answerReview).not.toHaveBeenCalled()
})

it('keeps the due count of the card on screen until the next card', async () => {
  const reviews = readingReviews(recallDue, nothingDue)
  await showReview(reviews, { answerReview: answering(correctSchool) })

  await typeAndCheck('school')

  expect(screen.getByText(es.reviewCorrect())).toBeTruthy()
  expect(screen.getByText(es.reviewDueCount({ count: 1 }))).toBeTruthy()
})

it('shows a refused answer by its kind', async () => {
  const answerReview = vi.fn(async () => ({ ok: false as const, refusal: 'ReviewNotDue' as const }))
  await showReview(recallDue, { answerReview })

  await typeAndCheck('school')

  expect(screen.getByText(es.refusalReviewNotDue())).toBeTruthy()
})

const goControls = (): ReadonlyArray<Element> => [...document.querySelectorAll('[data-tone="go"]')]

const pressNext = async (): Promise<void> => {
  fireEvent.click(screen.getByRole('button', { name: es.reviewNext() }))
  await passSeconds(0)
}

const classesOf = (element: Element): ReadonlyArray<string> =>
  (element.closest('p') ?? element).className.split(' ')

const drawnPathsOf = (icon: ReactElement): string => {
  const { container, unmount } = render(icon)
  const paths = container.querySelector('svg')?.innerHTML ?? ''
  unmount()
  return paths
}

const iconPathsIn = (region: HTMLElement): string | undefined =>
  region.querySelector('svg')?.innerHTML

const wrongSchool: ReviewAnswer['verdict'] = {
  kind: 'wrong',
  word: 'school',
  gloss: 'escuela',
  dueAt: '2026-09-22T12:30:00.000Z',
  stableWordCount: 0,
  retainedWordCount: 0,
  openedLevel: null,
}

const rightVerdict = (): HTMLElement => screen.getByRole('region', { name: es.reviewCorrect() })
const wrongVerdict = (): HTMLElement => screen.getByRole('region', { name: es.reviewWrong() })

it('holds at most one go on a review', async () => {
  const answerReview = vi
    .fn<ApiClient['answerReview']>()
    .mockResolvedValueOnce({ ok: true, value: { verdict: { kind: 'nearMiss' } } })
    .mockResolvedValue({ ok: true, value: { verdict: correctSchool } })
  await showReview(recallDue, { answerReview })
  expect(goControls()).toHaveLength(1)

  await typeAndCheck('schol')
  expect(screen.getByText(es.reviewNearMiss())).toBeTruthy()
  expect(goControls()).toHaveLength(1)

  await typeAndCheck('school')
  expect(screen.getByText(es.reviewCorrect())).toBeTruthy()
  expect(goControls()).toHaveLength(1)
})

it('changes the hue with the next card', async () => {
  const stillDue = withReviews([schoolRecall, homeRecognition], null)
  const reviews = readingReviews(stillDue, stillDue, stillDue)
  await showReview(reviews, { answerReview: answering(wrongSchool) })

  expect(screen.getByRole('region', { name: 'escuela' }).dataset.hue).toBe('peach')

  await typeAndCheck('wrong')
  expect(screen.getByRole('region', { name: 'escuela' }).dataset.hue).toBe('peach')

  await pressNext()
  expect(screen.getByRole('region', { name: 'escuela' }).dataset.hue).toBe('mint')

  await typeAndCheck('wrong')
  await pressNext()
  expect(screen.getByRole('region', { name: 'escuela' }).dataset.hue).toBe('periwinkle')
})

it('draws a card as one block with the word in word and the frame in reading', async () => {
  await showReview(homeDue)

  const block = screen.getByRole('region', { name: 'home' })

  expect(classesOf(within(block).getByRole('heading', { level: 2 }))).toContain('text-word')
  expect(classesOf(within(block).getByText('We have a new home in this town.'))).toContain(
    'text-reading',
  )
})

it('keeps the answer and the go off the block', async () => {
  await showReview(homeDue)

  const block = screen.getByRole('region', { name: 'home' })

  expect(within(block).queryByRole('radio', { name: 'hogar' })).toBeNull()
  expect(within(block).queryByRole('button')).toBeNull()
})

it('draws a choice as a row of radius md, 52 tall, in gloss', async () => {
  await showReview(homeDue)

  const row = screen.getByText('hogar')

  expect(classesOf(row)).toEqual(
    expect.arrayContaining(['min-h-secondary', 'rounded-md', 'text-gloss']),
  )
})

it('draws the progress line above the block and moves it with the answer', async () => {
  const reviews = readingReviews(
    withReviews([schoolRecall, homeRecognition], null),
    withReviews([homeRecognition], null),
  )
  await showReview(reviews, { answerReview: answering(correctSchool) })

  const line = screen.getByRole('progressbar', { hidden: true })
  const block = screen.getByRole('region', { name: 'escuela' })
  expect(line.compareDocumentPosition(block) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
  expect(line.getAttribute('aria-valuenow')).toBe('0')

  await typeAndCheck('school')
  expect(screen.getByRole('progressbar', { hidden: true }).getAttribute('aria-valuenow')).toBe('50')

  await pressNext()
  expect(screen.getByRole('progressbar', { hidden: true }).getAttribute('aria-valuenow')).toBe('50')
})

it('draws a right answer as a check and words in ink', async () => {
  await showReview(recallDue, { answerReview: answering(correctSchool) })

  await typeAndCheck('school')

  expect(iconPathsIn(rightVerdict())).toBe(drawnPathsOf(<CheckIcon sizeClass="size-icon" />))
  expect(classesOf(within(rightVerdict()).getByText(es.reviewCorrect()))).toContain('text-ink')
})

it('draws a wrong answer as a cross and the right answer in ink', async () => {
  await showReview(recallDue, { answerReview: answering(wrongSchool) })

  await typeAndCheck('wrong')

  const rightAnswer = within(wrongVerdict()).getByText(es.reviewRightAnswer(), { exact: false })
  expect(iconPathsIn(wrongVerdict())).toBe(drawnPathsOf(<CrossIcon sizeClass="size-icon" />))
  expect(classesOf(rightAnswer)).toContain('text-ink')
  expect(within(rightAnswer.closest('p') ?? rightAnswer).getByText('school')).toBeTruthy()
})

it.each<[string, ReviewAnswer['verdict'], () => HTMLElement]>([
  ['right', correctSchool, rightVerdict],
  ['wrong', wrongSchool, wrongVerdict],
])(
  'keeps a verdict off the warning and destructive pairs when %s',
  async (_kind, verdict, shown) => {
    await showReview(recallDue, { answerReview: answering(verdict) })

    await typeAndCheck('school')

    expect(shown().outerHTML).not.toMatch(/warning|destructive/)
  },
)

it.each<[string, Reviews | ApiClient['reviews']]>([
  ['a card', recallDue],
  ['nothing due', nothingDue],
  ['no cards', noCards],
  ['a failed read', async () => ({ ok: false as const, refusal: 'Unexpected' as const })],
])('holds one h1 on the review with %s', async (_state, shown) => {
  await showReview(shown)

  expect(screen.getAllByRole('heading', { level: 1 }).map((h1) => h1.textContent)).toEqual([
    es.reviewTitle(),
  ])
})

it('shows the skeleton when the reviews read is slow', async () => {
  await showReview(neverAnswering)

  await passSeconds(revealSeconds)

  expect(skeletonBlocks().length).toBeGreaterThan(0)
})

it('draws the skeleton shaped like the due line, a review card, its answer and the go', async () => {
  await showReview(neverAnswering)

  await passSeconds(revealSeconds)

  const heights = skeletonBlocks().map((block) =>
    block.className.split(' ').find((name) => /^(min-h|size)-/.test(name)),
  )
  expect(heights).toEqual(['min-h-control', 'size-place-card', 'size-thumbnail', 'min-h-action'])
})

it('draws no skeleton when the reviews answer inside the reveal delay', async () => {
  const slow = answeringOnDemand(recallDue)
  await showReview(slow.read)
  await passSeconds(revealSeconds / 2)

  slow.answer()
  await passSeconds(0)

  expect(skeletonBlocks()).toEqual([])
  expect(screen.getByText('escuela')).toBeDefined()
})

it('keeps the skeleton for the minimum hold when the reviews answer just after it appears', async () => {
  const slow = answeringOnDemand(recallDue)
  await showReview(slow.read)
  await passSeconds(revealSeconds)

  slow.answer()
  await passSeconds(holdSeconds / 2)

  expect(skeletonBlocks().length).toBeGreaterThan(0)
  expect(screen.queryByText('escuela')).toBeNull()
})

it('draws the due card once the minimum hold ends', async () => {
  const slow = answeringOnDemand(recallDue)
  await showReview(slow.read)
  await passSeconds(revealSeconds)
  slow.answer()

  await passSeconds(holdSeconds)

  expect(skeletonBlocks()).toEqual([])
  expect(screen.getByText('escuela')).toBeDefined()
})

it('keeps the loading line in a status region while the reviews read', async () => {
  await showReview(neverAnswering)

  expect(screen.getByRole('status').textContent).toBe(es.reviewLoading())
})

it('keeps the review title above the skeleton', async () => {
  await showReview(neverAnswering)

  await passSeconds(revealSeconds)

  expect(screen.getByRole('heading', { level: 1, name: es.reviewTitle() })).toBeDefined()
})

it('holds one h1 on the review with the reviews loading', async () => {
  await showReview(neverAnswering)

  expect(screen.getAllByRole('heading', { level: 1 }).map((h1) => h1.textContent)).toEqual([
    es.reviewTitle(),
  ])
})

it('draws no skeleton on a refused read of the reviews, only the retry', async () => {
  await showReview(refusedRead)

  await passSeconds(revealSeconds + holdSeconds)

  expect(skeletonBlocks()).toEqual([])
  expect(screen.getByRole('button', { name: es.reviewRetry() })).toBeDefined()
})

it('keeps the refused review on screen while its retry is on its way', async () => {
  const reviews = vi
    .fn<ApiClient['reviews']>()
    .mockImplementationOnce(refusedRead)
    .mockImplementation(neverAnswering)
  await showReview(reviews)

  fireEvent.click(screen.getByRole('button', { name: es.reviewRetry() }))
  await passSeconds(0)
  await passSeconds(revealSeconds + holdSeconds)

  expect(skeletonBlocks()).toEqual([])
  expect(screen.getByText(es.reviewFailed())).toBeDefined()
})

it('draws the nothing-due line with no skeleton on a fast read', async () => {
  await showReview(nothingDue)

  await passSeconds(revealSeconds + holdSeconds)

  expect(skeletonBlocks()).toEqual([])
  expect(screen.getByText(es.reviewNothingDue())).toBeDefined()
})

it('draws no skeleton under a card when a re-read after an answer is slow', async () => {
  const reviews = vi
    .fn<ApiClient['reviews']>()
    .mockResolvedValueOnce({ ok: true, value: recallDue })
    .mockImplementation(neverAnswering)
  await showReview(reviews, { answerReview: answering({ kind: 'nearMiss' }) })

  await typeAndCheck('schol')
  await passSeconds(revealSeconds + holdSeconds)

  expect(skeletonBlocks()).toEqual([])
  expect(screen.getByText('escuela')).toBeDefined()
})

const showReviewIn = async (
  language: CopyLanguage,
  overrides: Partial<ApiClient> = {},
): Promise<void> =>
  showReview(recallDue, {
    currentPlayer: async () => ({ ...knownPlayer, ...language }),
    town: async () => ({ ok: true, value: { ...knownTown, ...language } }),
    ...overrides,
  })

it('keeps the review card in Spanish and the title in English for an es player in the English phase', async () => {
  await showReviewIn({ scaffold: 'es', chromePhase: 'english' })

  expect(shownLinesDrawnAlone(en.reviewTitle(), 'en')).toHaveLength(1)
  expect(shownLinesDrawnAlone(es.reviewRecallPrompt(), 'es')).toHaveLength(1)
  expect(shownLinesDrawnAlone(es.reviewAnswerField(), 'es')).toHaveLength(1)
  expect(shownLinesDrawnAlone(es.reviewCheck(), 'es')).toHaveLength(1)
})

it('draws the review card in English under none', async () => {
  await showReviewIn({ scaffold: 'none', chromePhase: 'english' })

  expect(shownLinesDrawnAlone(en.reviewRecallPrompt(), 'en')).toHaveLength(1)
  expect(shownLinesDrawnAlone(en.reviewAnswerField(), 'en')).toHaveLength(1)
  expect(shownLinesDrawnAlone(en.reviewCheck(), 'en')).toHaveLength(1)
})

it('draws the nothing-due end of the reviews in English under none', async () => {
  await showReview(nothingDue, {
    currentPlayer: async () => ({ ...knownPlayer, scaffold: 'none', chromePhase: 'english' }),
    town: async () => ({
      ok: true,
      value: { ...knownTown, scaffold: 'none', chromePhase: 'english' },
    }),
  })

  expect(shownLinesDrawnAlone(en.reviewNothingDue(), 'en')).toHaveLength(1)
  expect(shownLinesDrawnAlone(en.reviewNextReview(), 'en')).toHaveLength(1)
  expect(shownLinesDrawnAlone(en.reviewBackToTown(), 'en')).toHaveLength(1)
})

const homeRecognitionUnderNone: DueReview = {
  ...homeRecognition,
  choices: [
    { choiceId: 'choice-a', gloss: 'a place where children go to learn' },
    { choiceId: 'choice-b', gloss: 'the place where you live' },
    { choiceId: 'choice-c', gloss: 'what you pay with when you buy things' },
  ],
}

const showCardIn = async (
  language: CopyLanguage,
  card: DueReview,
  overrides: Partial<ApiClient> = {},
): Promise<void> =>
  showReview(withReviews([card], null), {
    currentPlayer: async () => ({ ...knownPlayer, ...language }),
    town: async () => ({ ok: true, value: { ...knownTown, ...language } }),
    ...overrides,
  })

const choiceLanguages = (): ReadonlyArray<string | null | undefined> =>
  screen.getAllByRole('radio').map((choice) => choice.closest('label')?.getAttribute('lang'))

it('marks every choice of a recognition as Spanish for an es player', async () => {
  await showCardIn({ scaffold: 'es', chromePhase: 'english' }, homeRecognition)

  expect(choiceLanguages()).toEqual(['es', 'es', 'es'])
})

it('marks every choice of a recognition as English under none', async () => {
  await showCardIn({ scaffold: 'none', chromePhase: 'english' }, homeRecognitionUnderNone)

  expect(choiceLanguages()).toEqual(['en', 'en', 'en'])
})

it('marks the definition chosen and the right one as English after a wrong recognition under none', async () => {
  const answerReview = answering({
    kind: 'wrong',
    word: 'home',
    gloss: 'the place where you live',
    dueAt: readInstant,
    stableWordCount: 0,
    retainedWordCount: 0,
    openedLevel: null,
  })
  await showCardIn({ scaffold: 'none', chromePhase: 'english' }, homeRecognitionUnderNone, {
    answerReview,
  })

  fireEvent.click(screen.getByRole('radio', { name: 'what you pay with when you buy things' }))
  fireEvent.click(screen.getByRole('button', { name: en.reviewCheck() }))
  await passSeconds(0)

  const verdict = screen.getByRole('region', { name: en.reviewWrong() })
  expect(
    within(verdict).getByText('what you pay with when you buy things').getAttribute('lang'),
  ).toBe('en')
  expect(within(verdict).getByText('the place where you live').getAttribute('lang')).toBe('en')
})

const schoolRecallUnderNone: DueReview = {
  ...schoolRecall,
  gloss: 'a place where children go to learn',
}

it('marks the cue of a recall as Spanish for an es player', async () => {
  await showCardIn({ scaffold: 'es', chromePhase: 'english' }, schoolRecall)

  expect(screen.getByRole('heading', { name: 'escuela' }).getAttribute('lang')).toBe('es')
})

it('marks the cue of a recall as English under none', async () => {
  await showCardIn({ scaffold: 'none', chromePhase: 'english' }, schoolRecallUnderNone)

  expect(
    screen
      .getByRole('heading', { name: 'a place where children go to learn' })
      .getAttribute('lang'),
  ).toBe('en')
})

const ratesShownIn = async (
  language: CopyLanguage,
  check: string,
  field: string,
): Promise<void> => {
  const answerReview = answering({
    ...correctSchool,
    retainedLesson: null,
    earnedSkill: { ...foodSkill, level: 2, ratePerHourBefore: 120, ratePerHourAfter: 126 },
  })
  await showReviewIn(language, { answerReview })
  fireEvent.change(screen.getByLabelText(field), { target: { value: 'school' } })
  fireEvent.click(screen.getByRole('button', { name: check }))
  await passSeconds(0)
}

it('writes the rates of an earned skill in Spanish for an es player in the English phase', async () => {
  await ratesShownIn(
    { scaffold: 'es', chromePhase: 'english' },
    es.reviewCheck(),
    es.reviewAnswerField(),
  )

  expect(
    shownLinesDrawnAlone(
      es.reviewSkillRates({
        resource: capitalize(es.namesTownResourcesFood()),
        before: '120',
        after: '126',
      }),
      'es',
    ),
  ).toHaveLength(1)
})

it('draws the earned-skill verdict in Spanish only for an es player in the English phase', async () => {
  await ratesShownIn(
    { scaffold: 'es', chromePhase: 'english' },
    es.reviewCheck(),
    es.reviewAnswerField(),
  )

  const verdict = screen.getByRole('region', { name: es.reviewCorrect() })
  expect(Array.from(verdict.querySelectorAll('p'), (line) => line.textContent)).toEqual([
    'Correcto.',
    'Habilidad ganada: comida, nivel 2.',
    '+5 % de comida / h.',
    'Comida: +120 / h, ahora +126 / h',
    'Palabras: home, school',
  ])
})

it('writes the rates of an earned skill in English under none', async () => {
  await ratesShownIn(
    { scaffold: 'none', chromePhase: 'english' },
    en.reviewCheck(),
    en.reviewAnswerField(),
  )

  expect(
    shownLinesDrawnAlone(
      en.reviewSkillRates({
        resource: capitalize(en.namesTownResourcesFood()),
        before: '120',
        after: '126',
      }),
      'en',
    ),
  ).toHaveLength(1)
})
