import { readFile } from 'node:fs/promises'
import { join } from 'node:path'
import { compile } from '@tailwindcss/node'
import { expect, it } from 'vitest'
import { durations, easings } from './tokens'

const viewTransitionCss = async (): Promise<string> => {
  const base = import.meta.dirname
  const stylesheet = await compile(await readFile(join(base, 'styles.css'), 'utf8'), {
    base,
    onDependency: () => {},
  })
  const css = stylesheet.build([])
  return css.slice(css.indexOf('view-transition-name'))
}

it('runs a view transition over calm, on the standard easing', async () => {
  const css = await viewTransitionCss()

  const [group] = css.split('@media')
  expect(group).toContain('::view-transition-group(*) {')
  expect(group).toContain(`animation-duration: ${durations.calm};`)
  expect(group).toContain(`animation-timing-function: ${easings.standard};`)
})

it('runs a view transition in no time under reduced motion', async () => {
  const css = await viewTransitionCss()

  expect(css).toMatch(
    /@media \(prefers-reduced-motion: reduce\) \{\s+::view-transition-group\(\*\) \{\s+animation-duration: 0ms;/,
  )
})

it('moves only what has a name of its own, never the whole page', async () => {
  expect(await viewTransitionCss()).toMatch(/^view-transition-name: none;/)
})

it('leaves the clicks to the page while a view transition runs', async () => {
  expect(await viewTransitionCss()).toMatch(/::view-transition \{\s+pointer-events: none;/)
})
