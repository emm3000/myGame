import { render, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { Button } from './Button'
import { lineLabelOf } from './lineLabelOf'
import { RecordingLabel } from './RecordingLabel'

const drawRecord = ({ isRecording }: { readonly isRecording: boolean }): HTMLElement => {
  render(
    <Button type="button" tone="outlined">
      <RecordingLabel
        quiet={lineLabelOf('Record', 'en')}
        recording={lineLabelOf('Stop', 'en')}
        isRecording={isRecording}
        timeLeft="0:09"
      />
    </Button>,
  )
  return screen.getByRole('button')
}

const circleIn = (button: HTMLElement): Element | null =>
  button.querySelector('[data-icon="recording"] circle')

it('names the button Stop alone while it records, without the time left', () => {
  drawRecord({ isRecording: true })

  expect(screen.getByRole('button', { name: 'Stop' }).textContent).toContain('0:09')
})

it('names the button Record alone while nothing records', () => {
  drawRecord({ isRecording: false })

  expect(screen.getByRole('button', { name: 'Record' })).toBeDefined()
})

it('draws the time left in tabular figures', () => {
  drawRecord({ isRecording: true })

  expect(screen.getByText('0:09').classList.contains('tabular-nums')).toBe(true)
})

it('draws no circle while nothing records', () => {
  expect(circleIn(drawRecord({ isRecording: false }))).toBeNull()
})

it('rests the circle at a radius of 5 when motion is reduced', () => {
  expect(circleIn(drawRecord({ isRecording: true }))?.getAttribute('r')).toBe('5')
})

it('moves the circle only when motion is allowed', () => {
  const circle = circleIn(drawRecord({ isRecording: true }))

  expect([...(circle?.classList ?? [])].filter((name) => name.includes('animate-'))).toEqual([
    'motion-safe:animate-recording-circle',
  ])
})
