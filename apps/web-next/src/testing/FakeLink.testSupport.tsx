import type { LinkProps } from 'next/link'
import { type MouseEvent, type ReactElement, type ReactNode, useEffect } from 'react'
import type { Address } from '@/design-system/Address'
import { fakeRouter } from './fakeNavigation.testSupport'

interface FakeLinkProps extends LinkProps<Address> {
  readonly href: Address
  readonly children: ReactNode
}

export default function FakeLink({
  href,
  onNavigate,
  prefetch,
  ...attributes
}: FakeLinkProps): ReactElement {
  useEffect(() => {
    if (prefetch !== false) {
      fakeRouter.prefetch(href)
    }
  }, [href, prefetch])

  const follow = (click: MouseEvent): void => {
    click.preventDefault()
    let isPrevented = false
    onNavigate?.({
      preventDefault: () => {
        isPrevented = true
      },
    })
    if (!isPrevented) {
      fakeRouter.push(href)
    }
  }
  return <a {...attributes} href={href} onClick={follow} />
}
