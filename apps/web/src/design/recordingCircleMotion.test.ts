import { readFile } from 'node:fs/promises'
import { join } from 'node:path'
import { compile } from '@tailwindcss/node'
import { expect, it } from 'vitest'

const recordingCircleCss = async (): Promise<string> => {
  const base = join(import.meta.dirname, '..')
  const stylesheet = await compile(await readFile(join(base, 'styles.css'), 'utf8'), {
    base,
    onDependency: () => {},
  })
  return stylesheet.build(['motion-safe:animate-recording-circle'])
}

it("moves the recording circle on the working dots' wave", async () => {
  const css = await recordingCircleCss()

  expect(css.match(/animation: recording-circle .+(?=;)/g)).toEqual([
    'animation: recording-circle 1120ms ease-in-out 0ms infinite backwards',
  ])
})

it('swells the recording circle from a radius of 5 to 1.25 times it at calm', async () => {
  const css = await recordingCircleCss()

  const wave = css.slice(css.indexOf('@keyframes recording-circle {'))
  const waveMs = 1120
  const poses = [...wave.matchAll(/([\d.]+)% \{\s+r: ([\d.]+)px;/g)].map(([, percent, radius]) => [
    Math.round((Number(percent) / 100) * waveMs),
    Number(radius),
  ])
  expect(poses).toEqual([
    [0, 5],
    [320, 6.25],
    [640, 5],
    [1120, 5],
  ])
})

it('moves the recording circle only when motion is allowed', async () => {
  const css = await recordingCircleCss()

  const motionQuery = css.indexOf('@media (prefers-reduced-motion: no-preference)')
  expect(motionQuery).toBeGreaterThan(-1)
  expect(css.indexOf('animation: recording-circle')).toBeGreaterThan(motionQuery)
})
