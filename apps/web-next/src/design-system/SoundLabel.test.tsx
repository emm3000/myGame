import { render, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { Button } from './Button'
import { lineLabelOf } from './lineLabelOf'
import { SoundLabel } from './SoundLabel'

const drawListen = ({ isSounding }: { readonly isSounding: boolean }): HTMLElement => {
  render(
    <Button type="button" tone="outlined">
      <SoundLabel
        quiet={lineLabelOf('Listen', 'en')}
        sounding={lineLabelOf('Stop', 'en')}
        isSounding={isSounding}
      />
    </Button>,
  )
  return screen.getByRole('button')
}

const barsIn = (button: HTMLElement): ReadonlyArray<Element> => [
  ...button.querySelectorAll('[data-icon="sounding"] rect'),
]

it('names the button by the sounding label alone while it sounds', () => {
  drawListen({ isSounding: true })

  expect(screen.getByRole('button', { name: 'Stop' })).toBeDefined()
})

it('names the button by the quiet label alone while it is quiet', () => {
  drawListen({ isSounding: false })

  expect(screen.getByRole('button', { name: 'Listen' })).toBeDefined()
})

it('draws no mark while it is quiet', () => {
  expect(barsIn(drawListen({ isSounding: false }))).toEqual([])
})

it('rests the bars at 8, 16 and 8 high when motion is reduced', () => {
  const bars = barsIn(drawListen({ isSounding: true }))

  expect(bars.map((bar) => bar.getAttribute('height'))).toEqual(['8', '16', '8'])
})

it('moves the bars only when motion is allowed', () => {
  const bars = barsIn(drawListen({ isSounding: true }))

  expect(bars.map((bar) => [...bar.classList].filter((name) => name.includes('animate-')))).toEqual(
    [
      ['motion-safe:animate-sounding-bar-1'],
      ['motion-safe:animate-sounding-bar-2'],
      ['motion-safe:animate-sounding-bar-3'],
    ],
  )
})

it('hides the bars from assistive technology', () => {
  const bars = barsIn(drawListen({ isSounding: true }))

  expect(bars.map((bar) => bar.closest('[aria-hidden="true"]') !== null)).toEqual([
    true,
    true,
    true,
  ])
})
