import { en } from '@mygame/catalog'
import type { Metadata } from 'next'
import { Schibsted_Grotesk } from 'next/font/google'
import type { ReactElement, ReactNode } from 'react'
import { firstPaintThemeScript } from '@/design-system/firstPaintThemeScript'
import '@/design-system/styles.css'

const font = Schibsted_Grotesk({ subsets: ['latin'] })

export const metadata: Metadata = { title: en.shellTitle() }

export default function RootLayout({ children }: { readonly children: ReactNode }): ReactElement {
  return (
    <html lang="en" className={`${font.className} scroll-pb-foot`} suppressHydrationWarning>
      <head>
        {/* biome-ignore lint/security/noDangerouslySetInnerHtml: the text is our own, and React escapes a script given as a child */}
        <script dangerouslySetInnerHTML={{ __html: firstPaintThemeScript }} />
      </head>
      <body>{children}</body>
    </html>
  )
}
