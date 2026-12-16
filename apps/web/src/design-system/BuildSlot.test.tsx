import { render, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { BuildSlot } from './BuildSlot'
import { lineLabelOf } from './lineLabelOf'

it('shows the busy slot with its countdown', () => {
  render(
    <BuildSlot
      state={{
        kind: 'busy',
        title: lineLabelOf('Building', 'en'),
        buildingName: lineLabelOf('Sawmill', 'en'),
        levelLabel: lineLabelOf('Lv. 4 → 5', 'en'),
        remainingSeconds: 5880,
        time: lineLabelOf('1 h 38 min · 13:38', 'en'),
        totalSeconds: 20000,
        finishedLabel: lineLabelOf('Done', 'en'),
        cancel: {
          label: lineLabelOf('Cancel', 'en'),
          accessibleName: lineLabelOf('Cancel sawmill', 'en'),
          isWaiting: false,
          workingLine: lineLabelOf('Sending…', 'en'),
          onCancel: () => undefined,
        },
        refund: lineLabelOf('Cancelling refunds the whole cost.', 'en'),
      }}
    />,
  )

  expect(screen.getByRole('timer').textContent).toContain('1 h 38 min')
})

it('draws a both-phase title as English over Spanish, each line marked with its language', () => {
  render(
    <BuildSlot
      state={{
        kind: 'justFinished',
        title: {
          text: 'Building',
          language: 'en',
          translation: { text: 'Obra', language: 'es' },
        },
        buildingName: lineLabelOf('Sawmill', 'en'),
        levelLabel: lineLabelOf('Lv. 5', 'en'),
        message: lineLabelOf('Done.', 'en'),
      }}
    />,
  )

  const english = screen.getByText('Building')
  const translation = screen.getByText('Obra')

  expect(english.compareDocumentPosition(translation)).toBe(Node.DOCUMENT_POSITION_FOLLOWING)
  expect([english.getAttribute('lang'), translation.getAttribute('lang')]).toEqual(['en', 'es'])
})
