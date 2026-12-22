import { act, render, renderHook } from '@testing-library/react'
import { startTransition } from 'react'
import { beforeEach, expect, it, vi } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { isBusy, openTab, press, ScreenWithTab } from '@/testing/ScreenWithTab.testSupport'
import { startFakeApi, wrongAnswer } from '@/testing/startFakeApi.testSupport'
import { answerReview, type SendOutcome } from './sendApi'
import { useSend } from './useSend'

beforeEach(() => {
  fakeRouter.refresh.mockReset()
})

const unanswered = (): Promise<SendOutcome> => new Promise(() => undefined)

const accepted = async (): Promise<SendOutcome> => ({ kind: 'accepted' })

it('lets the player open another tab while the api has not answered', async () => {
  render(
    <ScreenWithTab
      useAction={() => {
        const { isSending, send } = useSend(unanswered)
        return { isBusy: isSending, start: send }
      }}
    />,
  )
  await press('Start')

  await press('Learn')

  expect(openTab()).toBe('Learn')
  expect(isBusy()).toBe(true)
})

it('stays working after the answer until the screen read again is drawn', async () => {
  let drawNewScreen = (): void => undefined
  const newScreen = new Promise<void>((resolve) => {
    drawNewScreen = resolve
  })
  fakeRouter.refresh.mockImplementation(() => startTransition(() => newScreen))
  render(
    <ScreenWithTab
      useAction={() => {
        const { isSending, send } = useSend(accepted)
        return { isBusy: isSending, start: send }
      }}
    />,
  )
  await press('Start')
  const isBusyWhileReading = isBusy()

  await act(async () => drawNewScreen())

  expect(isBusyWhileReading).toBe(true)
  expect(isBusy()).toBe(false)
})

it('sends only the first of two choices made at once', async () => {
  const request = vi.fn((_choice: 'start' | 'skip') => unanswered())
  const { result } = renderHook(() => useSend(request))

  await act(async () => {
    result.current.send('start')
    result.current.send('skip')
  })

  expect(request.mock.calls).toEqual([['start']])
})

it('hands over what the api answered', async () => {
  startFakeApi()
  const { result } = renderHook(() => useSend(() => answerReview('word-1', { answer: 'horario' })))

  await act(async () => result.current.send())

  const { outcome } = result.current
  expect(outcome?.kind === 'accepted' && outcome.answer.verdict).toEqual(wrongAnswer.verdict)
})
