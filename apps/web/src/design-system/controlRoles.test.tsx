import {
  createMemoryHistory,
  createRootRoute,
  createRouter,
  RouterProvider,
} from '@tanstack/react-router'
import { render, screen } from '@testing-library/react'
import type { ReactElement } from 'react'
import { expect, it } from 'vitest'
import { Button } from './Button'
import { ButtonLink } from './ButtonLink'
import type { ActionTone } from './buttonClassOf'
import { NavRow } from './NavRow'
import { Panel } from './Panel'
import { TextLink } from './TextLink'

const classesOf = (control: HTMLElement): ReadonlyArray<string> => control.className.split(' ')

const buttonClassesOf = (tone: ActionTone | 'link'): ReadonlyArray<string> => {
  render(
    <Button type="button" tone={tone}>
      Build
    </Button>,
  )
  return classesOf(screen.getByRole('button', { name: 'Build' }))
}

it('draws the go as go on on-go at radius md and height action', () => {
  expect(buttonClassesOf('go')).toEqual(
    expect.arrayContaining(['bg-go', 'text-on-go', 'text-button', 'rounded-md', 'min-h-action']),
  )
})

it('draws a local action as an ink outline at the control stroke, radius md and height secondary', () => {
  expect(buttonClassesOf('outlined')).toEqual(
    expect.arrayContaining([
      'border-control',
      'border-ink',
      'bg-transparent',
      'text-label',
      'text-ink',
      'rounded-md',
      'min-h-secondary',
    ]),
  )
})

it('outlines an action the town can take in go', () => {
  expect(buttonClassesOf('goOutlined')).toEqual(
    expect.arrayContaining([
      'border-control',
      'border-go',
      'bg-transparent',
      'text-ink',
      'rounded-md',
      'min-h-secondary',
    ]),
  )
})

it('draws a link that sends as an underlined label in ink with no frame', () => {
  const classes = buttonClassesOf('link')

  expect(classes).toEqual(
    expect.arrayContaining(['text-label', 'text-ink', 'underline', 'border-0', 'min-h-control']),
  )
})

const showLink = async (link: ReactElement): Promise<HTMLElement> => {
  const router = createRouter({
    routeTree: createRootRoute({ component: () => link }),
    history: createMemoryHistory({ initialEntries: ['/'] }),
  })
  render(<RouterProvider router={router} />)
  return screen.findByRole('link', { name: 'School' })
}

const door = (
  <ButtonLink to="/learn" tone="door">
    School
  </ButtonLink>
)

const goLink = (
  <ButtonLink to="/learn" tone="go">
    School
  </ButtonLink>
)

const outlinedLink = (
  <ButtonLink to="/learn" tone="outlined">
    School
  </ButtonLink>
)

const navRow = <NavRow to="/learn">School</NavRow>

const textLink = <TextLink to="/learn">School</TextLink>

const chevronOf = (control: HTMLElement): Element | null =>
  control.querySelector('svg[data-icon="forward"]')

it.each([
  ['door', door],
  ['nav row', navRow],
])('makes a %s an anchor with an address', async (_role, link) => {
  expect((await showLink(link)).getAttribute('href')).toBe('/learn')
})

it('draws a door in the outline of a local action', async () => {
  expect(classesOf(await showLink(door))).toEqual(
    expect.arrayContaining([
      'border-control',
      'border-ink',
      'bg-transparent',
      'rounded-md',
      'min-h-secondary',
      'text-label',
    ]),
  )
})

it.each([
  ['door', door],
  ['nav row', navRow],
])('ends a %s in a chevron', async (_role, link) => {
  const control = await showLink(link)

  expect(chevronOf(control)).not.toBeNull()
  expect(control.lastElementChild).toBe(chevronOf(control))
})

it.each([
  ['go', goLink],
  ['local action', outlinedLink],
  ['link', textLink],
])('draws no chevron on a %s that is an anchor', async (_role, link) => {
  expect(chevronOf(await showLink(link))).toBeNull()
})

it('draws a nav row with no closed frame at the secondary height', async () => {
  const classes = classesOf(await showLink(navRow))

  expect(classes).toEqual(expect.arrayContaining(['w-full', 'text-left', 'min-h-secondary']))
  expect(classes.filter((name) => /^(border(-control|-2)?|py-2|bg-go)$/.test(name))).toEqual([])
})

it('draws a link as an underlined label in ink', async () => {
  expect(classesOf(await showLink(textLink))).toEqual(
    expect.arrayContaining(['text-label', 'text-ink', 'underline', 'min-h-control']),
  )
})

const shapeOnPointerOrFocus = (classes: ReadonlyArray<string>): ReadonlyArray<string> =>
  classes.filter((name) =>
    /^(group-)?(hover|focus|focus-visible|focus-within):(?!outline-)/.test(name),
  )

const ringOutsideTheEdge = [
  'focus-visible:outline-3',
  'focus-visible:outline-offset-2',
  'focus-visible:outline-focus',
]

it.each<ActionTone | 'link'>(['go', 'outlined', 'goOutlined', 'link'])(
  'keeps the shape of a %s button under the pointer and the focus, its ring outside the edge',
  (tone) => {
    const classes = buttonClassesOf(tone)

    expect(shapeOnPointerOrFocus(classes)).toEqual([])
    expect(classes).toEqual(expect.arrayContaining(ringOutsideTheEdge))
  },
)

it.each([
  ['go', goLink],
  ['local action', outlinedLink],
  ['door', door],
  ['nav row', navRow],
  ['link', textLink],
])(
  'keeps the shape of a %s anchor under the pointer and the focus, its ring outside the edge',
  async (_role, link) => {
    const classes = classesOf(await showLink(link))

    expect(shapeOnPointerOrFocus(classes)).toEqual([])
    expect(classes).toEqual(expect.arrayContaining(ringOutsideTheEdge))
  },
)

it('draws no frame on a panel, which is not tappable', () => {
  render(
    <Panel element="article" toneClass="bg-surface-raised" spacingClass="p-5">
      A quiet town
    </Panel>,
  )

  expect(
    classesOf(screen.getByRole('article')).filter((name) => name.startsWith('border')),
  ).toEqual([])
})
