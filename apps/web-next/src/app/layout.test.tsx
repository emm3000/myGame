import { render } from '@testing-library/react'
import { renderToString } from 'react-dom/server'
import { afterEach, expect, it } from 'vitest'
import RootLayout, { metadata } from './layout'

afterEach(() => {
  localStorage.clear()
})

it('keeps room on the page for the sticky foot under a focused control', () => {
  expect(renderToString(<RootLayout>The open screen</RootLayout>)).toMatch(
    /<html[^>]*class="[^"]*scroll-pb-foot/,
  )
})

it('names the app after the name of each screen', () => {
  expect(metadata.title).toEqual({ default: 'Townword', template: '%s · Townword' })
})

it.each(['light', 'dark'])(
  'shows a picked %s when the browser draws the document, where the first paint script does not run',
  (theme) => {
    localStorage.setItem('myGame.pickedTheme', theme)

    render(<RootLayout>The open screen</RootLayout>, { container: document })

    expect(document.documentElement.dataset.theme).toBe(theme)
  },
)
