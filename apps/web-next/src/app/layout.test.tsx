import { en } from '@mygame/catalog'
import { renderToString } from 'react-dom/server'
import { expect, it } from 'vitest'
import RootLayout, { metadata } from './layout'

it('keeps room on the page for the sticky foot under a focused control', () => {
  expect(renderToString(<RootLayout>The open screen</RootLayout>)).toMatch(
    /<html[^>]*class="[^"]*scroll-pb-foot/,
  )
})

it("names the app in the browser's title", () => {
  expect(metadata.title).toBe(en.shellTitle())
})
