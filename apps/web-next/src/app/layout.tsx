import { en } from '@mygame/catalog'
import type { Metadata } from 'next'
import type { ReactElement, ReactNode } from 'react'
import { firstPaintThemeScript } from '@/design-system/firstPaintThemeScript'
import { HoldPickedTheme } from '@/design-system/HoldPickedTheme'
import '@/design-system/styles.css'

export const metadata: Metadata = {
  title: { default: en.shellTitle(), template: `%s · ${en.shellTitle()}` },
}

export default function RootLayout({ children }: { readonly children: ReactNode }): ReactElement {
  return (
    <html lang="en" className="scroll-pb-foot" suppressHydrationWarning>
      <head>
        <script>{firstPaintThemeScript}</script>
      </head>
      <body>
        <HoldPickedTheme />
        {children}
      </body>
    </html>
  )
}
