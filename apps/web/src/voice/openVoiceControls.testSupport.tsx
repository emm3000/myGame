import { es } from '@mygame/catalog'
import { act, fireEvent, type RenderResult, render, screen } from '@testing-library/react'
import type { ReactElement, ReactNode } from 'react'
import { PlayerCopyProvider } from '@/copy/PlayerCopyProvider'
import { BrowserRecorderContext } from './BrowserRecorderContext'
import type { BrowserVoice } from './BrowserVoice'
import { BrowserVoiceContext } from './BrowserVoiceContext'
import { type BrowserRecorderPorts, createBrowserRecorder } from './createBrowserRecorder'
import { fakeBrowserVoice } from './fakeBrowserVoice.testSupport'
import { fakeRecorderPorts } from './fakeRecorderPorts.testSupport'
import { MicrophoneDenialRegion } from './MicrophoneDenialRegion'
import { useMicrophoneDenial } from './useMicrophoneDenial'
import { VoiceControls } from './VoiceControls'

export const listen = es.lessonsLessonWordListen()

export const record = es.lessonsLessonWordRecord()

export const stop = es.lessonsLessonWordRecordStop()

export const playYours = es.lessonsLessonWordTakePlay()

export const buttonNamed = (name: string): HTMLElement => screen.getByRole('button', { name })

export const isShown = (name: string): boolean => screen.queryByRole('button', { name }) !== null

export const tap = (name: string): Promise<void> =>
  act(async () => void fireEvent.click(buttonNamed(name)))

export const homeFrame = 'This is my home.'

export const townFrame = 'I like this town.'

export interface Devices {
  readonly browserVoice?: BrowserVoice
  readonly recorderPorts?: BrowserRecorderPorts
}

export const renderWithDevices = (
  drawn: ReactElement,
  {
    browserVoice = fakeBrowserVoice({ canSpeak: true }),
    recorderPorts = fakeRecorderPorts(),
  }: Devices,
): RenderResult => {
  const recorder = createBrowserRecorder(recorderPorts)
  const wrapper = ({ children }: { readonly children: ReactNode }): ReactElement => (
    <PlayerCopyProvider scaffold="es" chromePhase="scaffold">
      <BrowserVoiceContext value={browserVoice}>
        <BrowserRecorderContext value={recorder}>{children}</BrowserRecorderContext>
      </BrowserVoiceContext>
    </PlayerCopyProvider>
  )
  return render(drawn, { wrapper })
}

export function ControlsUnderADenial({ frame }: { readonly frame: string }): ReactElement {
  const denial = useMicrophoneDenial()
  return (
    <>
      <VoiceControls frame={frame} spokenLines={[frame]} denial={denial} />
      <MicrophoneDenialRegion denial={denial} />
    </>
  )
}

const keptTakeToLoad = (): Promise<void> => act(async () => undefined)

export interface OpenVoiceControls {
  readonly showFrame: (frame: string) => Promise<void>
}

export const openVoiceControls = async (devices: Devices = {}): Promise<OpenVoiceControls> => {
  const { rerender } = renderWithDevices(<ControlsUnderADenial frame={homeFrame} />, devices)
  const showFrame = (frame: string): Promise<void> =>
    act(async () => rerender(<ControlsUnderADenial frame={frame} />))
  await keptTakeToLoad()
  return { showFrame }
}

export interface HeldPromise {
  readonly promise: Promise<void>
  readonly release: () => Promise<void>
}

export const heldPromise = (): HeldPromise => {
  let resolve = (): void => undefined
  const promise = new Promise<void>((settle) => {
    resolve = settle
  })
  return { promise, release: () => act(async () => resolve()) }
}
