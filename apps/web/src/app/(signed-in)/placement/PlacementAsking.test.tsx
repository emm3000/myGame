import { es } from '@mygame/catalog'
import type { Placement, PlacementAnswers } from '@mygame/contracts'
import { act, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { shownLinesDrawnAlone } from '@/copy/lineDrawnAlone.testSupport'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { type FakeApi, knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  type AskingPlacement,
  button,
  choose,
  closedWithScores,
  firstBandAsked,
  openPlacement,
  press,
  secondBandAsked,
} from './openPlacement.testSupport'

const sendFirstBand = es.placementSendBand({ band: 1 })

const secondWordProgress = es.placementProgress({ number: 2, total: 2 })

const startAsking = (start: Partial<FakeApi> = {}): FakeApi =>
  startFakeApi({ placement: firstBandAsked, ...start })

const answerBothWords = async (): Promise<void> => {
  await choose('casa')
  await press(es.placementNext())
  await choose('agua')
}

type Choice = AskingPlacement['items'][number]['choices'][number]

const withChoices = (change: (choice: Choice) => Choice): Placement => ({
  ...firstBandAsked,
  items: firstBandAsked.items.map((item) => ({ ...item, choices: item.choices.map(change) })),
})

const askingWith = (gloss: string): Placement => ({
  kind: 'asking',
  band: 1,
  scores: [],
  items: [{ wordId: 'word-house', word: 'house', choices: [{ choiceId: 'choice-house', gloss }] }],
})

it('asks one word with its choices', async () => {
  startAsking()

  await openPlacement()

  expect(screen.getByRole('heading', { name: 'house' })).toBeDefined()
  expect(screen.getByRole('radio', { name: 'perro' })).toBeDefined()
  expect(screen.getByRole('radio', { name: 'casa' })).toBeDefined()
  expect(screen.queryByText('water')).toBeNull()
})

it.each([
  { language: 'es', scaffold: 'es', gloss: 'casa' },
  { language: 'en', scaffold: 'none', gloss: 'a building where people live' },
] as const)('marks each choice as $language with $scaffold help', async (help) => {
  startAsking({
    learner: { ...knownLearner, scaffold: help.scaffold, chromePhase: 'english' },
    placement: askingWith(help.gloss),
  })

  await openPlacement()

  expect(screen.getByRole('radio', { name: help.gloss })).toBeDefined()
  expect(shownLinesDrawnAlone(help.gloss, help.language)).toHaveLength(1)
})

it('blocks the next word and says why until a meaning is chosen', async () => {
  startAsking()
  await openPlacement()
  const isBlockedBefore = button(es.placementNext()).getAttribute('aria-disabled')
  const reasonBefore = screen.queryByText(es.placementChoose())

  await choose('casa')

  expect(isBlockedBefore).toBe('true')
  expect(reasonBefore).not.toBeNull()
  expect(button(es.placementNext()).getAttribute('aria-disabled')).toBeNull()
})

it('sends the answers of the band in one request, and reads the learner again', async () => {
  const sent: unknown[] = []
  const api = startAsking({
    answerPlacementAnswer: (answers) => {
      sent.push(answers)
      api.placement = closedWithScores
      return Response.json(closedWithScores)
    },
  })
  await openPlacement()
  await answerBothWords()
  api.asked.length = 0

  await press(sendFirstBand)

  const answers: PlacementAnswers = {
    band: 1,
    answers: [
      { wordId: 'word-house', choiceId: 'choice-house' },
      { wordId: 'word-water', choiceId: 'choice-water' },
    ],
  }
  expect(sent).toEqual([answers])
  expect(api.asked).toContain('http://api.test/learner')
  expect(screen.getByText(es.placementResultBand({ band: 1, score: 21 }))).toBeDefined()
})

it('sends one request for a double click', async () => {
  const api = startAsking({ answerPlacementAnswer: () => new Promise(() => undefined) })
  await openPlacement()
  await answerBothWords()
  api.asked.length = 0

  await act(async () => {
    button(sendFirstBand).click()
    button(sendFirstBand).click()
  })

  expect(api.asked).toEqual(['/api/placement/answers'])
  expect(button(sendFirstBand).getAttribute('aria-busy')).toBe('true')
})

it('asks the next band under the score of the one sent', async () => {
  const api = startAsking({
    answerPlacementAnswer: () => {
      api.placement = secondBandAsked
      return Response.json(secondBandAsked)
    },
  })
  await openPlacement()
  await answerBothWords()

  await press(sendFirstBand)

  expect(screen.getByRole('heading', { name: 'road' })).toBeDefined()
  expect(screen.getByText(es.placementResultBand({ band: 1, score: 21 }))).toBeDefined()
})

it('keeps the answers and says why when the api is stopped, and a second try sends them', async () => {
  const sent: unknown[] = []
  const api = startAsking({
    answerPlacementAnswer: (answers) => {
      sent.push(answers)
      api.placement = closedWithScores
      return Response.json(closedWithScores)
    },
  })
  await openPlacement()
  await answerBothWords()
  api.isStopped = true
  await press(sendFirstBand)
  const reason = screen.getByRole('alert').textContent
  const isChosenKept = screen.getByRole<HTMLInputElement>('radio', { name: 'agua' }).checked
  const readsAfterRefusal = fakeRouter.refresh.mock.calls.length
  api.isStopped = false

  await press(sendFirstBand)

  expect([reason, isChosenKept, readsAfterRefusal]).toEqual([es.refusalUnexpected(), true, 0])
  expect(sent).toHaveLength(1)
  expect(screen.getByRole('heading', { name: es.placementResultTitle() })).toBeDefined()
})

it('draws the band the api asks now when it refuses one sent before', async () => {
  const api = startAsking({ answerPlacementAnswer: () => new Response(null, { status: 409 }) })
  await openPlacement()
  await answerBothWords()
  api.placement = secondBandAsked

  await press(sendFirstBand)

  expect(screen.getByRole('heading', { name: 'road' })).toBeDefined()
  expect(screen.queryByRole('alert')).toBeNull()
})

it('keeps the answers and says why when the api refuses the band it still asks', async () => {
  startAsking({ answerPlacementAnswer: () => new Response(null, { status: 500 }) })
  await openPlacement()
  await answerBothWords()

  await press(sendFirstBand)

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
  expect(screen.getByRole<HTMLInputElement>('radio', { name: 'agua' }).checked).toBe(true)
})

it('keeps the word shown and its answer when the placement is read again', async () => {
  startAsking()
  await openPlacement()
  await answerBothWords()
  const chosen = screen.getByRole<HTMLInputElement>('radio', { name: 'agua' })
  chosen.focus()

  await act(async () => fakeRouter.refresh())

  expect(screen.getByText(secondWordProgress)).toBeDefined()
  expect(screen.getByRole<HTMLInputElement>('radio', { name: 'agua' }).checked).toBe(true)
  expect(button(sendFirstBand).getAttribute('aria-disabled')).toBeNull()
  expect(document.activeElement).toBe(chosen)
})

it('starts the band again when the api now offers other choices for its words', async () => {
  const api = startAsking()
  await openPlacement()
  await answerBothWords()
  api.placement = withChoices(({ choiceId, gloss }) => ({ choiceId: `new-${choiceId}`, gloss }))

  await act(async () => fakeRouter.refresh())

  expect(screen.getByText(es.placementProgress({ number: 1, total: 2 }))).toBeDefined()
  expect(screen.getByRole<HTMLInputElement>('radio', { name: 'casa' }).checked).toBe(false)
})

it('keeps the answers when the same choices come in another language', async () => {
  const api = startAsking()
  await openPlacement()
  await answerBothWords()
  api.placement = withChoices(({ choiceId, gloss }) => ({ choiceId, gloss: `${gloss} in English` }))

  await act(async () => fakeRouter.refresh())

  expect(screen.getByText(secondWordProgress)).toBeDefined()
  expect(screen.getByRole<HTMLInputElement>('radio', { name: 'agua in English' }).checked).toBe(
    true,
  )
})
