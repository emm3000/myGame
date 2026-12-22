import { en } from '@mygame/catalog'
import type { ReactElement } from 'react'

export default function EmptyPage(): ReactElement {
  return (
    <main className="min-h-screen bg-surface p-4">
      <h1 className="font-sans text-display text-ink">{en.shellTitle()}</h1>
    </main>
  )
}
