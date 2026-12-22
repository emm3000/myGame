import { type ReactElement, type ReactNode, Suspense } from 'react'
import { ShellWaiting } from '@/shell/ShellWaiting'
import { SignedInShell } from '@/shell/SignedInShell'

export default function SignedInLayout({
  children,
}: {
  readonly children: ReactNode
}): ReactElement {
  return (
    <Suspense fallback={<ShellWaiting />}>
      <SignedInShell>{children}</SignedInShell>
    </Suspense>
  )
}
