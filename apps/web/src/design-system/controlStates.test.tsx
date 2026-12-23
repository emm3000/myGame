import { act, fireEvent, render, screen } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import { Button } from './Button'
import type { ButtonState } from './ButtonState'
import { lineLabelOf } from './lineLabelOf'

const working: ButtonState = { kind: 'working', line: lineLabelOf('Sending…', 'en') }

const blocked: ButtonState = {
  kind: 'blocked',
  reason: lineLabelOf('You need 50 more material.', 'en'),
  ready: lineLabelOf('Ready in 5 min', 'en'),
}

const marked: ButtonState = { ...blocked, kind: 'marked' }

const buildButton = (state: ButtonState, onClick?: () => void): HTMLElement => {
  render(
    <Button type="button" tone="goOutlined" state={state} onClick={onClick}>
      Build
    </Button>,
  )
  return screen.getByRole('button', { name: 'Build' })
}

const isInView = (text: string): boolean => screen.getByText(text).closest('.sr-only') === null

it('draws the three working dots on a working button', () => {
  expect(buildButton(working).querySelectorAll('[data-working-dot]')).toHaveLength(3)
})

it('says in view, on the working button, what is happening', () => {
  const button = buildButton(working)

  expect(button.contains(screen.getByText('Sending…'))).toBe(true)
  expect(isInView('Sending…')).toBe(true)
})

it('keeps the name of a working button and describes it by what is happening', () => {
  buildButton(working)

  expect(screen.getByRole('button', { name: 'Build', description: 'Sending…' })).toBeDefined()
})

it('announces a working button busy', () => {
  expect(buildButton(working).getAttribute('aria-busy')).toBe('true')
})

it('never fires the action of a working button', () => {
  const onClick = vi.fn()

  fireEvent.click(buildButton(working, onClick))

  expect(onClick).not.toHaveBeenCalled()
})

it('keeps the focus on a button that starts to work', () => {
  const { rerender } = render(
    <Button type="button" tone="go">
      Build
    </Button>,
  )
  const button = screen.getByRole('button', { name: 'Build' })
  act(() => button.focus())

  rerender(
    <Button type="button" tone="go" state={working}>
      Build
    </Button>,
  )

  expect(document.activeElement).toBe(button)
})

it('draws no underline on a working link, which keeps no frame', () => {
  render(
    <Button type="button" tone="link" state={working}>
      Send again
    </Button>,
  )
  const classes = screen.getByRole('button', { name: 'Send again' }).className.split(' ')

  expect(classes).toContain('border-0')
  expect(classes).not.toContain('underline')
})

it.each([blocked, marked])('draws the dashed frame on a $kind button', (state) => {
  expect(buildButton(state).className.split(' ')).toContain('border-dashed')
})

it.each([blocked, marked])('draws a lock on a $kind button', (state) => {
  expect(buildButton(state).querySelectorAll('svg[data-icon="lock"]')).toHaveLength(1)
})

it.each([blocked, marked])('says in view why a button is $kind', (state) => {
  buildButton(state)

  expect(isInView('You need 50 more material.')).toBe(true)
})

it.each([blocked, marked])('says in view what lifts a $kind button', (state) => {
  buildButton(state)

  expect(isInView('Ready in 5 min')).toBe(true)
})

it('describes a blocked button by its reason and what lifts it', () => {
  buildButton(blocked)

  expect(
    screen.getByRole('button', {
      name: 'Build',
      description: 'You need 50 more material. Ready in 5 min',
    }),
  ).toBeDefined()
})

it('draws no lock and no dots on a button that can be pressed', () => {
  expect(buildButton({ kind: 'can' }).querySelector('svg')).toBeNull()
})

it('describes a working button that announces its reason by what is happening', () => {
  render(
    <Button type="button" tone="goOutlined" state={working} announcesReason>
      Send
    </Button>,
  )
  const described = screen.getByRole('button', { name: 'Send' }).getAttribute('aria-describedby')

  expect(document.querySelectorAll(`[id="${described}"]`)).toHaveLength(1)
})
