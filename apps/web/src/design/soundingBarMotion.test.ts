import { readFile } from 'node:fs/promises'
import { join } from 'node:path'
import { compile } from '@tailwindcss/node'
import { expect, it } from 'vitest'

const soundingBarUtilities = ['1', '2', '3'].map((bar) => `motion-safe:animate-sounding-bar-${bar}`)

const soundingBarCss = async (): Promise<string> => {
  const base = join(import.meta.dirname, '..')
  const stylesheet = await compile(await readFile(join(base, 'styles.css'), 'utf8'), {
    base,
    onDependency: () => {},
  })
  return stylesheet.build(soundingBarUtilities)
}

it("starts each sounding bar one stagger after the bar before it, on the working dots' wave", async () => {
  const css = await soundingBarCss()

  expect(css.match(/animation: sounding-bar .+(?=;)/g)).toEqual([
    'animation: sounding-bar 1120ms ease-in-out 0ms infinite backwards',
    'animation: sounding-bar 1120ms ease-in-out 160ms infinite backwards',
    'animation: sounding-bar 1120ms ease-in-out 320ms infinite backwards',
  ])
})

it('swells a sounding bar from 6 to 16 high at calm, around its middle', async () => {
  const css = await soundingBarCss()

  const wave = css.slice(css.indexOf('@keyframes sounding-bar {'))
  const waveMs = 1120
  const poses = [...wave.matchAll(/([\d.]+)% \{\s+y: ([\d.]+)px;\s+height: ([\d.]+)px;/g)].map(
    ([, percent, top, height]) => [
      Math.round((Number(percent) / 100) * waveMs),
      Number(top),
      Number(height),
    ],
  )
  expect(poses).toEqual([
    [0, 9, 6],
    [320, 4, 16],
    [640, 9, 6],
    [1120, 9, 6],
  ])
})

it('moves the sounding bars only when motion is allowed', async () => {
  const css = await soundingBarCss()

  const motionQuery = css.indexOf('@media (prefers-reduced-motion: no-preference)')
  expect(motionQuery).toBeGreaterThan(-1)
  expect(css.indexOf('animation: sounding-bar')).toBeGreaterThan(motionQuery)
})
