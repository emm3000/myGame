import { es } from '@mygame/catalog'
import { act, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { type FakeBrowserVoice, fakeBrowserVoice } from './fakeBrowserVoice.testSupport'
import { ListenButton } from './ListenButton'
import {
  buttonNamed,
  homeFrame,
  isShown,
  listen,
  openVoiceControls,
  renderWithDevices,
  stop,
  tap,
} from './openVoiceControls.testSupport'

it('says the lines it is given, in order', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  renderWithDevices(<ListenButton spokenLines={['home', homeFrame]} />, { browserVoice })

  await tap(listen)

  expect(browserVoice.saidLines).toEqual(['home', homeFrame])
})

it('draws Listen blocked with its reason when the browser has no voice for it', async () => {
  await openVoiceControls({ browserVoice: fakeBrowserVoice({ canSpeak: false }) })

  expect(buttonNamed(listen).getAttribute('aria-disabled')).toBe('true')
  expect(screen.queryByText(es.lessonsLessonWordListenBlocked())).not.toBeNull()
})

it('says nothing at a tap on Listen while it is blocked', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: false })
  await openVoiceControls({ browserVoice })

  await tap(listen)

  expect(browserVoice.saidLines).toEqual([])
})

it('opens Listen when the voice list arrives late', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: false })
  await openVoiceControls({ browserVoice })

  act(() => browserVoice.gainVoice())

  expect(buttonNamed(listen).getAttribute('aria-disabled')).toBeNull()
  expect(screen.queryByText(es.lessonsLessonWordListenBlocked())).toBeNull()
})

it('keeps speaking when the screen is read again with the same frame', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  const { showFrame } = await openVoiceControls({ browserVoice })
  await tap(listen)

  await showFrame(homeFrame)

  expect(browserVoice.isSpeaking()).toBe(true)
})

it('reads Listen until the voice sounds', async () => {
  await openVoiceControls()

  await tap(listen)

  expect([isShown(listen), isShown(stop)]).toEqual([true, false])
})

it('asks the voice again at a second tap before it sounds', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  await openVoiceControls({ browserVoice })
  await tap(listen)

  await tap(listen)

  expect(browserVoice.saidLines).toEqual([homeFrame, homeFrame])
})

const openWhileTheVoiceSounds = async (): Promise<FakeBrowserVoice> => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  await openVoiceControls({ browserVoice })
  await tap(listen)
  act(() => browserVoice.startSound())
  return browserVoice
}

it('reads Stop on Listen once the voice sounds', async () => {
  await openWhileTheVoiceSounds()

  expect([isShown(listen), isShown(stop)]).toEqual([false, true])
})

it('reads Listen again when the voice ends', async () => {
  const browserVoice = await openWhileTheVoiceSounds()

  act(() => browserVoice.endSound())

  expect([isShown(listen), isShown(stop)]).toEqual([true, false])
})

it('stops the voice at a tap on Listen while it sounds', async () => {
  const browserVoice = await openWhileTheVoiceSounds()

  await tap(stop)

  expect(browserVoice.isSpeaking()).toBe(false)
})

it('keeps the focus on Listen from its start to its stop', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  await openVoiceControls({ browserVoice })
  act(() => buttonNamed(listen).focus())
  await tap(listen)
  act(() => browserVoice.startSound())

  await tap(stop)

  expect(document.activeElement).toBe(buttonNamed(listen))
})

it('announces no sound: the new label is all a screen reader gets', async () => {
  await openWhileTheVoiceSounds()

  const announced = [...document.querySelectorAll('[aria-live]')].map(
    ({ textContent }) => textContent,
  )
  expect(announced.join('')).toBe('')
  expect(buttonNamed(stop).hasAttribute('aria-pressed')).toBe(false)
})
