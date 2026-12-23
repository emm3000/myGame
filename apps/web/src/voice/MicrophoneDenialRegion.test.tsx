import { es } from '@mygame/catalog'
import { expect, it } from 'vitest'
import { fakeRecorderPorts } from './fakeRecorderPorts.testSupport'
import { openVoiceControls, record, tap, townFrame } from './openVoiceControls.testSupport'

const denialsAnnounced = (): ReadonlyArray<Element> =>
  [...document.querySelectorAll('[aria-live="polite"] [lang]')].filter(
    ({ textContent }) => textContent === es.lessonsLessonWordRecordDenied(),
  )

const denyingMicrophone = () => ({ recorderPorts: fakeRecorderPorts({ refusal: 'denied' }) })

it('announces a denied microphone once, not again at the next frame', async () => {
  const { showFrame } = await openVoiceControls(denyingMicrophone())
  const announcedBefore = denialsAnnounced()
  await tap(record)
  const announcedAtDenial = denialsAnnounced()

  await showFrame(townFrame)

  expect([announcedBefore.length, announcedAtDenial.length]).toEqual([0, 1])
  expect(denialsAnnounced()).toHaveLength(1)
  expect(denialsAnnounced()[0]).toBe(announcedAtDenial[0])
})

it('announces the denial in the language it is written in', async () => {
  await openVoiceControls(denyingMicrophone())

  await tap(record)

  expect(denialsAnnounced()[0]?.getAttribute('lang')).toBe('es')
})
