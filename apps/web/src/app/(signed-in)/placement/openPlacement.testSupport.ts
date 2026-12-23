import type { Placement } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner } from '@/testing/startFakeApi.testSupport'
import PlacementPage from './page'

export const openPlacement = (): Promise<void> => openSignedIn('/placement', PlacementPage)

export const button = (name: string): HTMLElement => screen.getByRole('button', { name })

export const press = (name: string): Promise<void> =>
  act(async () => void fireEvent.click(button(name)))

export const choose = (gloss: string): Promise<void> =>
  act(async () => void fireEvent.click(screen.getByRole('radio', { name: gloss })))

export type AskingPlacement = Extract<Placement, { readonly kind: 'asking' }>

export const firstBandAsked: AskingPlacement = {
  kind: 'asking',
  band: 1,
  scores: [],
  items: [
    {
      wordId: 'word-house',
      word: 'house',
      choices: [
        { choiceId: 'choice-dog', gloss: 'perro' },
        { choiceId: 'choice-house', gloss: 'casa' },
      ],
    },
    {
      wordId: 'word-water',
      word: 'water',
      choices: [
        { choiceId: 'choice-water', gloss: 'agua' },
        { choiceId: 'choice-walk', gloss: 'caminar' },
      ],
    },
  ],
}

export const secondBandAsked: Placement = {
  kind: 'asking',
  band: 2,
  scores: [{ band: 1, score: 21, takenAt: knownLearner.readAt, isPlacedOut: true }],
  items: [
    {
      wordId: 'word-road',
      word: 'road',
      choices: [
        { choiceId: 'choice-road', gloss: 'camino' },
        { choiceId: 'choice-bread', gloss: 'pan' },
      ],
    },
  ],
}

export const closedWithScores: Placement = {
  kind: 'closed',
  scores: [
    { band: 1, score: 21, takenAt: knownLearner.readAt, isPlacedOut: true },
    { band: 2, score: 30, takenAt: knownLearner.readAt, isPlacedOut: false },
  ],
}

export const closedWithoutScores: Placement = { kind: 'closed', scores: [] }
