import { readFile } from 'node:fs/promises'
import { join } from 'node:path'
import { compile } from '@tailwindcss/node'
import { expect, it } from 'vitest'
import { durations, easings } from './tokens'

const baseCss = async (): Promise<string> => {
  const base = import.meta.dirname
  const stylesheet = await compile(await readFile(join(base, 'styles.css'), 'utf8'), {
    base,
    onDependency: () => {},
  })
  return stylesheet.build([])
}

const ruleOf = (css: string, selector: string): string => {
  const start = css.indexOf(`${selector} {`)
  return start === -1 ? '' : css.slice(start, css.indexOf('}', start))
}

it('runs a view transition over calm, on the standard easing', async () => {
  const group = ruleOf(await baseCss(), '::view-transition-group(*)')

  expect(group).toContain(`animation-duration: ${durations.calm};`)
  expect(group).toContain(`animation-timing-function: ${easings.standard};`)
})

it('runs a view transition in no time under reduced motion', async () => {
  const css = await baseCss()
  const reducedMotion = css.slice(css.indexOf('@media (prefers-reduced-motion: reduce)'))

  expect(ruleOf(reducedMotion, '::view-transition-group(*)')).toContain(
    `animation-duration: ${durations.instant};`,
  )
})

it('moves only what has a name of its own, never the whole page', async () => {
  expect(await baseCss()).toMatch(/:root \{\s+view-transition-name: none;/)
})

it('leaves the clicks to the page while a view transition runs', async () => {
  expect(ruleOf(await baseCss(), '::view-transition')).toContain('pointer-events: none;')
})
