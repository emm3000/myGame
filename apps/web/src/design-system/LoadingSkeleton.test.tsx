import { act, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { LoadingSkeleton, type LoadingSkeletonProps } from './LoadingSkeleton'
import { lineLabelOf } from './lineLabelOf'
import { skeletonBlocks, workingDots } from './loadingSkeleton.testSupport'
import { numberBefore } from './numberBefore'
import { durations } from './tokens'

const revealMs = numberBefore('ms', durations.reveal)
const loadingLine = 'Reading your town'

beforeEach(() => {
  vi.useFakeTimers()
})

afterEach(() => {
  vi.useRealTimers()
})

const skeleton = (
  <LoadingSkeleton
    line={lineLabelOf(loadingLine, 'en')}
    groups={[['place-card', 'action'], ['thumbnail']]}
  />
)

const pass = (milliseconds: number): void => {
  act(() => {
    vi.advanceTimersByTime(milliseconds)
  })
}

it('draws the three working dots from the first frame', () => {
  render(skeleton)

  expect(workingDots()).toHaveLength(3)
})

it('keeps the working dots once the blocks join them', () => {
  render(skeleton)

  pass(revealMs)

  expect(workingDots()).toHaveLength(3)
})

it('hides the working dots from assistive technology', () => {
  render(skeleton)

  const isHidden = workingDots().map((dot) => dot.closest('[aria-hidden="true"]') !== null)
  expect(isHidden).toEqual([true, true, true])
})

it('moves each working dot in its turn, and only under motion-safe', () => {
  render(skeleton)

  const motionClasses = workingDots().map((dot) =>
    [...dot.classList].filter((name) => name.includes('animate-')),
  )
  expect(motionClasses).toEqual([
    ['motion-safe:animate-working-dot-1'],
    ['motion-safe:animate-working-dot-2'],
    ['motion-safe:animate-working-dot-3'],
  ])
})

it('draws no block before the reveal delay', () => {
  render(skeleton)

  pass(revealMs - 1)

  expect(skeletonBlocks()).toEqual([])
})

it('draws one block per entry once the reveal delay passes', () => {
  render(skeleton)

  pass(revealMs)

  expect(skeletonBlocks()).toHaveLength(3)
})

const columnClassesOf = (groups: LoadingSkeletonProps['groups']): ReadonlyArray<string> => {
  render(<LoadingSkeleton line={lineLabelOf(loadingLine, 'en')} groups={groups} />)
  pass(revealMs)
  const grid = skeletonBlocks()[0]?.parentElement?.parentElement
  return (grid?.className ?? '').split(' ').filter((name) => name.includes('grid-cols'))
}

it('sets two groups side by side from lg', () => {
  expect(columnClassesOf([['action'], ['thumbnail']])).toEqual(['lg:grid-cols-2'])
})

it('keeps a single group the full width of its column at lg', () => {
  expect(columnClassesOf([['action']])).toEqual([])
})

it('keeps the loading line in a status region from the first frame', () => {
  render(skeleton)

  expect(screen.getByRole('status').textContent).toBe(loadingLine)
})

it('keeps the loading line visually hidden before the reveal delay', () => {
  render(skeleton)

  pass(revealMs - 1)

  expect(screen.getByRole('status').className.split(' ')).toContain('sr-only')
})

it('draws the loading line beside the dots once the reveal delay passes', () => {
  render(skeleton)

  pass(revealMs)

  expect(screen.getByRole('status').className.split(' ')).not.toContain('sr-only')
})

it('keeps one status region across the reveal, so the loading line is spoken once', () => {
  render(skeleton)
  const firstRegion = screen.getByRole('status')

  pass(revealMs)

  expect(screen.getByRole('status')).toBe(firstRegion)
})

it('hides the blocks from assistive technology', () => {
  render(skeleton)
  pass(revealMs)

  expect(skeletonBlocks().filter((block) => !block.closest('[aria-hidden="true"]'))).toEqual([])
})

it('draws the blocks solid on surface-sunken, never dashed', () => {
  render(skeleton)
  pass(revealMs)

  const classes = skeletonBlocks().map((block) => block.className.split(' '))
  expect(classes.filter((names) => !names.includes('bg-surface-sunken'))).toEqual([])
  expect(classes.flat().filter((name) => name.includes('dashed'))).toEqual([])
})

it('pulses only under motion-safe, never through the default animate-pulse', () => {
  render(skeleton)
  pass(revealMs)

  const motionClasses = skeletonBlocks().flatMap((block) =>
    block.className.split(' ').filter((name) => name.includes('animate-')),
  )
  expect(motionClasses).toEqual([
    'motion-safe:animate-skeleton-pulse',
    'motion-safe:animate-skeleton-pulse',
    'motion-safe:animate-skeleton-pulse',
  ])
})

it('marks each line of a both-phase loading line with its language', () => {
  render(
    <LoadingSkeleton
      line={{
        text: 'Reading your town',
        language: 'en',
        translation: { text: 'Leyendo tu pueblo', language: 'es' },
      }}
      groups={[['action']]}
    />,
  )

  expect(screen.getByRole('status').textContent).toBe('Reading your town Leyendo tu pueblo')
  expect([
    screen.getByText('Reading your town').getAttribute('lang'),
    screen.getByText('Leyendo tu pueblo').getAttribute('lang'),
  ]).toEqual(['en', 'es'])
})
