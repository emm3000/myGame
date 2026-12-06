import { fireEvent, render, screen } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import { Button } from './Button'
import type { ButtonState } from './ButtonState'
import type { ActionTone } from './buttonClassOf'
import type { Label } from './Label'
import { lineLabelOf } from './lineLabelOf'

const reason = lineLabelOf('You need 50 more material.', 'en')

const blocked: ButtonState = { kind: 'blocked', reason }

const marked: ButtonState = { kind: 'marked', reason }

const working: ButtonState = { kind: 'working', line: lineLabelOf('Sending…', 'en') }

it('never fires the action of a blocked button when pressed', () => {
  const onClick = vi.fn()
  render(
    <Button type="button" tone="go" state={blocked} onClick={onClick}>
      Upgrade
    </Button>,
  )

  fireEvent.click(screen.getByRole('button', { name: 'Upgrade' }))

  expect(onClick).not.toHaveBeenCalled()
})

it('never submits its form when a blocked submit button is pressed', () => {
  const onSubmit = vi.fn()
  render(
    <form
      onSubmit={(event) => {
        event.preventDefault()
        onSubmit()
      }}
    >
      <Button type="submit" tone="go" state={blocked}>
        Recruit
      </Button>
    </form>,
  )

  fireEvent.click(screen.getByRole('button', { name: 'Recruit' }))

  expect(onSubmit).not.toHaveBeenCalled()
})

it('fires the action of a marked button when pressed', () => {
  const onClick = vi.fn()
  render(
    <Button type="button" tone="go" state={marked} onClick={onClick}>
      Upgrade
    </Button>,
  )

  fireEvent.click(screen.getByRole('button', { name: 'Upgrade' }))

  expect(onClick).toHaveBeenCalledTimes(1)
})

it('never announces a marked button disabled, since it still acts', () => {
  render(
    <Button type="button" tone="go" state={marked}>
      Upgrade
    </Button>,
  )

  expect(screen.getByRole('button', { name: 'Upgrade' }).getAttribute('aria-disabled')).toBeNull()
})

it('fires the action of an available button when pressed', () => {
  const onClick = vi.fn()
  render(
    <Button type="button" tone="go" onClick={onClick}>
      Upgrade
    </Button>,
  )

  fireEvent.click(screen.getByRole('button', { name: 'Upgrade' }))

  expect(onClick).toHaveBeenCalledTimes(1)
})

const classesOf = (
  tone: ActionTone | 'link',
  state: ButtonState = { kind: 'can' },
): ReadonlyArray<string> => {
  render(
    tone === 'link' ? (
      <Button type="button" tone="link">
        Upgrade
      </Button>
    ) : (
      <Button type="button" tone={tone} state={state}>
        Upgrade
      </Button>
    ),
  )
  return screen.getByRole('button', { name: 'Upgrade' }).className.split(' ')
}

it('keeps a blocked local action at its secondary height', () => {
  expect(classesOf('outlined', blocked)).toContain('min-h-secondary')
})

it('holds a link that sends at the touch target width', () => {
  expect(classesOf('link')).toContain('min-w-12')
})

it.each<[ActionTone | 'link', boolean]>([
  ['go', true],
  ['outlined', false],
  ['goOutlined', false],
  ['link', false],
])('fills the go alone: %s filled is %s', (tone, isFilled) => {
  expect(classesOf(tone).includes('bg-go')).toBe(isFilled)
})

it('centers what a working action says', () => {
  expect(classesOf('outlined', working)).toContain('justify-center')
})

it('marks its name with the language of a name read in one language', () => {
  render(
    <Button type="button" tone="outlined" accessibleName={lineLabelOf('Detener granja', 'es')}>
      Detener
    </Button>,
  )

  expect(screen.getByRole('button', { name: 'Detener granja' }).getAttribute('lang')).toBe('es')
})

it('marks no language on a name read in two languages', () => {
  const stop: Label = {
    text: 'Stop farm',
    language: 'en',
    translation: { text: 'Detener granja', language: 'es' },
  }
  render(
    <Button type="button" tone="outlined" accessibleName={stop}>
      Stop
    </Button>,
  )

  expect(
    screen.getByRole('button', { name: 'Stop farm Detener granja' }).hasAttribute('lang'),
  ).toBe(false)
})

const readingWordClasses = (): ReadonlyArray<string> => {
  render(
    <Button type="button" tone="readingWord">
      home
    </Button>,
  )
  return screen.getByRole('button', { name: 'home' }).className.split(' ')
}

it('draws a reading word inline on the reading line in on-block ink at the touch target', () => {
  expect(readingWordClasses()).toEqual(
    expect.arrayContaining([
      'inline-flex',
      'align-baseline',
      'border-0',
      'p-0',
      'text-reading',
      'text-on-block',
      'underline',
      'min-h-control',
      'min-w-12',
      'focus-visible:outline-on-block',
    ]),
  )
})

it('draws a reading word without the border, padding and focus color of an action', () => {
  expect(readingWordClasses()).not.toEqual(
    expect.arrayContaining([expect.stringMatching(/^(border|py-2|focus-visible:outline-focus)$/)]),
  )
})

const rowClasses = (): ReadonlyArray<string> => {
  render(
    <Button type="button" tone="row">
      Lesson 2
    </Button>,
  )
  return screen.getByRole('button', { name: 'Lesson 2' }).className.split(' ')
}

it('draws a row full width and left-aligned at the secondary height', () => {
  expect(rowClasses()).toEqual(
    expect.arrayContaining([
      'flex',
      'w-full',
      'text-left',
      'min-h-secondary',
      'focus-visible:outline-focus',
      'border-0',
      'bg-transparent',
    ]),
  )
})

it('draws a row without the border, the fill and the vertical padding of an action', () => {
  expect(rowClasses()).not.toEqual(
    expect.arrayContaining([expect.stringMatching(/^(border|py-2|bg-go)$/)]),
  )
})
